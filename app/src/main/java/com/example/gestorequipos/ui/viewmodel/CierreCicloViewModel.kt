package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.ProyectoRepositorio
import com.example.gestorequipos.datos.repositorio.Resultado
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.modelo.InformeContribucion
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CierreCicloUiState(
    val proyecto: Proyecto? = null,
    val informe: List<InformeContribucion> = emptyList(),
    /** Usuario con la sesión abierta. */
    val usuario: Usuario? = null,
    val cargando: Boolean = true,
    val error: String? = null
) {
    /** true si el último ciclo sigue abierto y el usuario es su coordinador. */
    val puedeCerrar: Boolean
        get() {
            val ciclo = proyecto?.ciclos?.lastOrNull() ?: return false
            return !ciclo.cerrado && usuario != null && ciclo.coordinador.id == usuario.id
        }
}

class CierreCicloViewModel(
    proyectoId: String,
    private val proyectoRepositorio: ProyectoRepositorio,
    sesionRepositorio: SesionRepositorio
) : ViewModel() {

    private val error = MutableStateFlow<String?>(null)

    val estado: StateFlow<CierreCicloUiState> = combine(
        proyectoRepositorio.proyecto(proyectoId),
        proyectoRepositorio.informe(proyectoId),
        sesionRepositorio.usuarioActual,
        error
    ) { proyecto, informe, usuario, error ->
        CierreCicloUiState(proyecto, informe, usuario, cargando = false, error = error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CierreCicloUiState())

    /** Cierra el ciclo; solo puede hacerlo su coordinador. */
    fun cerrarCiclo(cicloId: String) {
        val usuario = estado.value.usuario ?: return
        viewModelScope.launch {
            val resultado = proyectoRepositorio.cerrarCiclo(cicloId, usuario.id)
            if (resultado is Resultado.Error) error.value = resultado.mensaje
        }
    }

    fun limpiarError() {
        error.value = null
    }
}
