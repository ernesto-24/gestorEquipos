package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.ConsejoRepositorio
import com.example.gestorequipos.modelo.Consejo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Todo lo que la pantalla necesita para dibujarse. */
data class ConsejoUiState(
    val consejo: Consejo? = null,
    val cargando: Boolean = false,
    val error: String? = null
)

/** ViewModel: guarda el estado de la pantalla y habla con el repositorio. */
class ConsejoViewModel(
    private val repositorio: ConsejoRepositorio
) : ViewModel() {

    // _estado (privado) se puede cambiar; estado (público) la pantalla solo lo lee.
    private val _estado = MutableStateFlow(ConsejoUiState())
    val estado: StateFlow<ConsejoUiState> = _estado.asStateFlow()

    // Al abrir la pantalla ya se pide el primer consejo.
    init {
        cargar()
    }

    /** Pide un consejo a la API y actualiza el estado. */
    fun cargar() {
        // viewModelScope: la corrutina se cancela sola si se cierra el ViewModel.
        viewModelScope.launch {
            // 1. Avisamos que está cargando y borramos el error anterior.
            _estado.value = _estado.value.copy(cargando = true, error = null)
            try {
                // 2. Llamada a la red (puede fallar).
                val consejo = repositorio.obtenerConsejo()
                _estado.value = ConsejoUiState(consejo = consejo)
            } catch (e: Exception) {
                // 3. Sin internet, error del servidor o JSON raro: mostramos un mensaje.
                _estado.value = _estado.value.copy(
                    cargando = false,
                    error = "No se pudo cargar el consejo: ${e.message}"
                )
            }
        }
    }
}
