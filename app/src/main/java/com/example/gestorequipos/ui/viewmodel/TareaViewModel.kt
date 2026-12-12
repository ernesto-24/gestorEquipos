package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.ProyectoRepositorio
import com.example.gestorequipos.datos.repositorio.Resultado
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.datos.repositorio.TareaRepositorio
import com.example.gestorequipos.modelo.Adjunto
import com.example.gestorequipos.modelo.Ciclo
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.Tarea
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TareaUiState(
    val tarea: Tarea? = null,
    /** El proyecto de la tarea: de aquí salen los miembros y la plantilla de pesos. */
    val proyecto: Proyecto? = null,
    val usuario: Usuario? = null,
    val cargando: Boolean = true,
    val error: String? = null
) {
    /** El ciclo al que pertenece la tarea. */
    val ciclo: Ciclo? get() = tarea?.let { t -> proyecto?.ciclos?.firstOrNull { c -> c.tareas.any { it.id == t.id } } }

    /** true si el usuario coordina el ciclo de la tarea, el ciclo sigue abierto y la tarea no está hecha. */
    val puedeAsignar: Boolean
        get() {
            val ciclo = ciclo ?: return false
            return usuario != null && ciclo.coordinador.id == usuario.id && !ciclo.cerrado &&
                tarea?.estado != EstadoTarea.HECHA
        }
}

class TareaViewModel(
    private val tareaId: String,
    proyectoId: String,
    private val tareaRepositorio: TareaRepositorio,
    proyectoRepositorio: ProyectoRepositorio,
    sesionRepositorio: SesionRepositorio
) : ViewModel() {

    private val error = MutableStateFlow<String?>(null)

    val estado: StateFlow<TareaUiState> = combine(
        tareaRepositorio.tarea(tareaId),
        proyectoRepositorio.proyecto(proyectoId),
        sesionRepositorio.usuarioActual,
        error
    ) { tarea, proyecto, usuario, error ->
        TareaUiState(tarea, proyecto, usuario, cargando = false, error = error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TareaUiState())

    /** Elige al responsable de la tarea; solo puede hacerlo el coordinador del ciclo. */
    fun asignar(usuarioId: String) {
        val solicitante = estado.value.usuario ?: return
        ejecutar(alTerminar = {}) { tareaRepositorio.asignar(tareaId, usuarioId, solicitante.id) }
    }

    fun votar(nivelId: String) {
        val usuario = estado.value.usuario ?: return
        ejecutar(alTerminar = {}) { tareaRepositorio.votar(tareaId, usuario.id, nivelId) }
    }

    fun entregar(mensaje: String, adjuntos: List<Adjunto>, alTerminar: () -> Unit) {
        val autor = estado.value.usuario ?: return
        ejecutar(alTerminar) { tareaRepositorio.entregar(tareaId, autor.id, mensaje, adjuntos) }
    }

    fun revisar(entregaId: String, aprobada: Boolean) {
        val revisor = estado.value.usuario ?: return
        ejecutar(alTerminar = {}) { tareaRepositorio.revisar(entregaId, revisor.id, aprobada) }
    }

    fun limpiarError() {
        error.value = null
    }

    private fun ejecutar(alTerminar: () -> Unit, accion: suspend () -> Resultado<*>) {
        viewModelScope.launch {
            when (val resultado = accion()) {
                is Resultado.Exito -> alTerminar()
                is Resultado.Error -> error.value = resultado.mensaje
            }
        }
    }
}
