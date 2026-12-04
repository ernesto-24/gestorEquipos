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
    /** false hasta que DataStore responde si hay una sesión guardada. */
    val sesionComprobada: Boolean = false,
    val modoRegistro: Boolean = false,
    val cargando: Boolean = false,
    val error: String? = null
)

class AccesoViewModel(private val sesionRepositorio: SesionRepositorio) : ViewModel() {

    /** Lo que depende solo del formulario (modo, envío en curso y error). */
    private val formulario = MutableStateFlow(AccesoUiState())

    val estado: StateFlow<AccesoUiState> =
        combine(sesionRepositorio.usuarioActual, formulario) { usuario, datosFormulario ->
            datosFormulario.copy(usuario = usuario, sesionComprobada = true)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccesoUiState())

    fun cambiarModo() = formulario.update { it.copy(modoRegistro = !it.modoRegistro, error = null) }

    fun iniciarSesion(correo: String, contrasena: String) = enviar {
        sesionRepositorio.iniciarSesion(correo, contrasena)
    }

    fun registrarse(nombre: String, correo: String, contrasena: String) = enviar {
        sesionRepositorio.registrarse(nombre, correo, contrasena)
    }

    fun limpiarError() = formulario.update { it.copy(error = null) }

    private fun enviar(accion: suspend () -> Resultado<Usuario>) {
        if (formulario.value.cargando) return
        viewModelScope.launch {
            formulario.update { it.copy(cargando = true, error = null) }
            val resultado = accion()
            formulario.update { it.copy(cargando = false, error = (resultado as? Resultado.Error)?.mensaje) }
        }
    }
}
