package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.ProyectoRepositorio
import com.example.gestorequipos.datos.repositorio.Resultado
import com.example.gestorequipos.modelo.InformeContribucion
import com.example.gestorequipos.modelo.Proyecto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CierreCicloUiState(
    val proyecto: Proyecto? = null,
    val informe: List<InformeContribucion> = emptyList(),
    val cargando: Boolean = true,
    val error: String? = null
)

class CierreCicloViewModel(
    proyectoId: String,
    private val proyectoRepositorio: ProyectoRepositorio
) : ViewModel() {

    private val error = MutableStateFlow<String?>(null)

    val estado: StateFlow<CierreCicloUiState> = combine(
        proyectoRepositorio.proyecto(proyectoId),
        proyectoRepositorio.informe(proyectoId),
        error
    ) { proyecto, informe, error ->
        CierreCicloUiState(proyecto, informe, cargando = false, error = error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CierreCicloUiState())

    fun cerrarCiclo(cicloId: String) {
        viewModelScope.launch {
            val resultado = proyectoRepositorio.cerrarCiclo(cicloId)
            if (resultado is Resultado.Error) error.value = resultado.mensaje
        }
    }

    fun limpiarError() {
        error.value = null
    }
}
