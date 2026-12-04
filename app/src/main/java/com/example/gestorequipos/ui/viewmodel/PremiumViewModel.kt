package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PremiumUiState(
    val usuario: Usuario? = null,
    val cargando: Boolean = true,
    val error: String? = null
)

class PremiumViewModel(private val sesionRepositorio: SesionRepositorio) : ViewModel() {

    private val error = MutableStateFlow<String?>(null)

    val estado: StateFlow<PremiumUiState> =
        combine(sesionRepositorio.usuarioActual, error) { usuario, error ->
            PremiumUiState(usuario, cargando = false, error = error)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PremiumUiState())

    fun mejorarAPremium(alTerminar: () -> Unit) {
        viewModelScope.launch {
            try {
                sesionRepositorio.mejorarAPremium()
                alTerminar()
            } catch (e: Exception) {
                error.value = "No se pudo cambiar el plan"
            }
        }
    }

    fun limpiarError() {
        error.value = null
    }
}
