package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.AvatarRepositorio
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
import kotlinx.coroutines.flow.stateIn

data class PerfilUiState(
    val usuario: Usuario? = null,
    /** Avatares que tuvo el usuario, del actual al más viejo. */
    val historial: List<EntradaHistorialAvatar> = emptyList(),
    val cargando: Boolean = true,
    /** Se cargó el usuario pero el historial está en la nube y no hubo conexión. */
    val sinConexion: Boolean = false
)

/**
 * Página personal del usuario: sus datos y el historial de sus avatares (guardado en la nube),
 * que se actualiza solo cada [intervaloActualizacion] mientras la pantalla está abierta.
 */
class PerfilViewModel(
    avatarRepositorio: AvatarRepositorio,
    sesionRepositorio: SesionRepositorio,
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
}
