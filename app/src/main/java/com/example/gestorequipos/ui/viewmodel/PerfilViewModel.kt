package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.AvatarRepositorio
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.modelo.EntradaHistorialAvatar
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class PerfilUiState(
    val usuario: Usuario? = null,
    /** Avatares que tuvo el usuario, del actual al más viejo. */
    val historial: List<EntradaHistorialAvatar> = emptyList(),
    val cargando: Boolean = true
)

/** Página personal del usuario: sus datos y el historial de sus avatares. */
class PerfilViewModel(
    avatarRepositorio: AvatarRepositorio,
    sesionRepositorio: SesionRepositorio
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<PerfilUiState> = sesionRepositorio.usuarioActual
        .flatMapLatest { usuario ->
            if (usuario == null) {
                flowOf(PerfilUiState(cargando = false))
            } else {
                avatarRepositorio.historial(usuario.id).map { historial ->
                    PerfilUiState(usuario = usuario, historial = historial, cargando = false)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PerfilUiState())
}
