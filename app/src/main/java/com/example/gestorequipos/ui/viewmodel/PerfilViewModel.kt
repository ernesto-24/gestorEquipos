package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.AvatarRepositorio
import com.example.gestorequipos.datos.repositorio.Resultado
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.modelo.EntradaHistorialAvatar
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PerfilUiState(
    val usuario: Usuario? = null,
    /** Avatares que tuvo el usuario, del actual al más viejo. */
    val historial: List<EntradaHistorialAvatar> = emptyList(),
    val cargando: Boolean = true,
    /** Se cargó el usuario pero el historial está en la nube y no hubo conexión. */
    val sinConexion: Boolean = false
)

/** Diálogo para eliminar la cuenta. */
data class EliminarCuentaUiState(
    val eliminando: Boolean = false,
    val error: String? = null
)

/**
 * Página personal del usuario: sus datos y el historial de sus avatares (guardado en la nube),
 * que se actualiza solo cada [intervaloActualizacion] mientras la pantalla está abierta.
 */
class PerfilViewModel(
    avatarRepositorio: AvatarRepositorio,
    private val sesionRepositorio: SesionRepositorio,
    /** Cada cuánto se vuelve a consultar la nube mientras el perfil está abierto (milisegundos). */
    private val intervaloActualizacion: Long = 5_000
) : ViewModel() {

    private val recargas = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<PerfilUiState> = combine(sesionRepositorio.usuarioActual, recargas) { usuario, _ -> usuario }
        .flatMapLatest { usuario ->
            flow {
                if (usuario == null) {
                    emit(PerfilUiState(cargando = false))
                    return@flow
                }
                // El usuario se ve enseguida; el historial llega cuando responde la nube.
                emit(PerfilUiState(usuario = usuario, cargando = true))
                var ultimo: PerfilUiState? = null
                // Mientras el perfil está abierto, se vuelve a leer la nube cada pocos segundos, así
                // se ven los cambios hechos desde el panel de SQLite Cloud. Al salir de la pantalla
                // el flujo deja de recogerse y las consultas paran solas.
                while (true) {
                    val historial = avatarRepositorio.historial(usuario)
                    val nuevo = when {
                        historial != null -> PerfilUiState(usuario = usuario, historial = historial, cargando = false)
                        // Si falla una actualización, se sigue mostrando lo último que llegó.
                        ultimo != null && !ultimo.sinConexion -> ultimo
                        else -> PerfilUiState(usuario = usuario, cargando = false, sinConexion = true)
                    }
                    if (nuevo != ultimo) emit(nuevo)
                    ultimo = nuevo
                    delay(intervaloActualizacion)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PerfilUiState())

    /** Vuelve a pedir el historial a la nube (por ejemplo, después de quedarse sin internet). */
    fun recargar() {
        recargas.value++
    }

    private val _eliminarCuenta = MutableStateFlow(EliminarCuentaUiState())
    val eliminarCuenta: StateFlow<EliminarCuentaUiState> = _eliminarCuenta.asStateFlow()

    /** Borra la cuenta de Firebase; al terminar bien la sesión ya está cerrada. */
    fun eliminarCuenta(contrasena: String, alTerminar: () -> Unit) {
        if (_eliminarCuenta.value.eliminando) return
        _eliminarCuenta.value = EliminarCuentaUiState(eliminando = true)
        viewModelScope.launch {
            when (val resultado = sesionRepositorio.eliminarCuenta(contrasena)) {
                is Resultado.Exito -> {
                    _eliminarCuenta.value = EliminarCuentaUiState()
                    alTerminar()
                }
                is Resultado.Error -> _eliminarCuenta.value = EliminarCuentaUiState(error = resultado.mensaje)
            }
        }
    }

    fun limpiarErrorEliminarCuenta() {
        _eliminarCuenta.value = _eliminarCuenta.value.copy(error = null)
    }
}
