package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.ProyectoRepositorio
import com.example.gestorequipos.datos.repositorio.Resultado
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MisProyectosUiState(
    val usuario: Usuario? = null,
    val proyectos: List<Proyecto> = emptyList(),
    val cargando: Boolean = true,
    val error: String? = null,
    /** true si el error es por el límite de proyectos del plan GRATIS (se ofrece ir a Premium). */
    val limiteAlcanzado: Boolean = false
)

class MisProyectosViewModel(
    private val sesionRepositorio: SesionRepositorio,
    private val proyectoRepositorio: ProyectoRepositorio
) : ViewModel() {

    private val error = MutableStateFlow<String?>(null)
    private val limiteAlcanzado = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val usuarioYProyectos = sesionRepositorio.usuarioActual.flatMapLatest { usuario ->
        if (usuario == null) {
            flowOf(null to emptyList())
        } else {
            proyectoRepositorio.misProyectos(usuario.id).map { usuario to it }
        }
    }

    val estado: StateFlow<MisProyectosUiState> =
        combine(usuarioYProyectos, error, limiteAlcanzado) { (usuario, proyectos), error, limite ->
            MisProyectosUiState(usuario, proyectos, cargando = false, error = error, limiteAlcanzado = limite)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MisProyectosUiState())

    fun crearProyecto(nombre: String, alCrear: () -> Unit) {
        val usuario = estado.value.usuario ?: return
        viewModelScope.launch {
            when (val resultado = proyectoRepositorio.crearProyecto(nombre, usuario)) {
                is Resultado.Exito -> alCrear()
                is Resultado.Error -> {
                    // Mismo conteo que hace el repositorio: proyectos creados por el usuario.
                    val maximo = usuario.plan.maxProyectos
                    val creados = estado.value.proyectos.count { it.creador.id == usuario.id }
                    limiteAlcanzado.value = maximo != null && creados >= maximo
                    error.value = resultado.mensaje
                }
            }
        }
    }

    /** Al borrar la sesión, `usuarioActual` pasa a null y la navegación vuelve al login. */
    fun cerrarSesion() {
        viewModelScope.launch { sesionRepositorio.cerrarSesion() }
    }

    fun limpiarError() {
        error.value = null
        limiteAlcanzado.value = false
    }
}
