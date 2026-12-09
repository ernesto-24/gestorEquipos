package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.Resultado
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccesoUiState(
    /** Usuario con sesión iniciada; si no es null, la app entra directo a Mis proyectos. */
    val usuario: Usuario? = null,
    /** false hasta que Firebase responde si hay una sesión guardada. */
    val sesionComprobada: Boolean = false,
    val modoRegistro: Boolean = false,
    val cargando: Boolean = false,
    val error: String? = null,
    /** Aviso que no es un error, por ejemplo "Te enviamos un correo...". */
    val info: String? = null
)

class AccesoViewModel(private val sesionRepositorio: SesionRepositorio) : ViewModel() {

    /** Lo que depende solo del formulario (modo, envío en curso y error). */
    private val formulario = MutableStateFlow(AccesoUiState())

    val estado: StateFlow<AccesoUiState> =
        combine(sesionRepositorio.usuarioActual, formulario) { usuario, datosFormulario ->
            datosFormulario.copy(usuario = usuario, sesionComprobada = true)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccesoUiState())

    fun cambiarModo() = formulario.update { it.copy(modoRegistro = !it.modoRegistro, error = null, info = null) }

    fun iniciarSesion(correo: String, contrasena: String) = enviar {
        sesionRepositorio.iniciarSesion(correo, contrasena)
    }

    fun registrarse(nombre: String, correo: String, contrasena: String) = enviar {
        sesionRepositorio.registrarse(nombre, correo, contrasena)
    }

    /** Firebase manda al correo un enlace para elegir una contraseña nueva. */
    fun recuperarContrasena(correo: String) = enviar(
        alTerminarBien = "Te enviamos un correo para restablecer la contraseña. Revisa también el spam."
    ) {
        sesionRepositorio.enviarCorreoDeRecuperacion(correo)
    }

    fun limpiarError() = formulario.update { it.copy(error = null) }

    /**
     * Al entrar bien no se navega desde aquí: cambia `usuarioActual` y la navegación reacciona sola.
     * [alTerminarBien] es el aviso que se muestra si sale bien (si hace falta alguno).
     */
    private fun enviar(alTerminarBien: String? = null, accion: suspend () -> Resultado<Unit>) {
        if (formulario.value.cargando) return
        viewModelScope.launch {
            formulario.update { it.copy(cargando = true, error = null, info = null) }
            val resultado = accion()
            formulario.update {
                when (resultado) {
                    is Resultado.Exito -> it.copy(cargando = false, info = alTerminarBien)
                    is Resultado.Error -> it.copy(cargando = false, error = resultado.mensaje)
                }
            }
        }
    }
}
