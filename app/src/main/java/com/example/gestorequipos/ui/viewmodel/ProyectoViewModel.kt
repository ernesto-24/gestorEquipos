package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.ProyectoRepositorio
import com.example.gestorequipos.datos.repositorio.Resultado
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.datos.repositorio.TareaRepositorio
import com.example.gestorequipos.modelo.Ciclo
import com.example.gestorequipos.modelo.PlantillaPesos
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

data class ProyectoUiState(
    val proyecto: Proyecto? = null,
    val plantillas: List<PlantillaPesos> = emptyList(),
    /** Usuario con la sesión abierta. */
    val usuario: Usuario? = null,
    val cargando: Boolean = true,
    val error: String? = null
) {
    /** El último ciclo del proyecto, o null si todavía no se abrió ninguno. */
    val cicloActual: Ciclo? get() = proyecto?.ciclos?.lastOrNull()

    /** true si el usuario creó el proyecto. */
    val esCreador: Boolean get() = proyecto != null && proyecto.creador.id == usuario?.id
}

class ProyectoViewModel(
    private val proyectoId: String,
    private val proyectoRepositorio: ProyectoRepositorio,
    private val tareaRepositorio: TareaRepositorio,
    sesionRepositorio: SesionRepositorio
) : ViewModel() {

    private val error = MutableStateFlow<String?>(null)

    val estado: StateFlow<ProyectoUiState> = combine(
        proyectoRepositorio.proyecto(proyectoId),
        proyectoRepositorio.plantillas(),
        sesionRepositorio.usuarioActual,
        error
    ) { proyecto, plantillas, usuario, error ->
        ProyectoUiState(proyecto, plantillas, usuario, cargando = false, error = error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProyectoUiState())

    fun agregarMiembro(correo: String, alTerminar: () -> Unit) = ejecutar(alTerminar) {
        proyectoRepositorio.agregarMiembro(proyectoId, correo)
    }

    fun crearTarea(titulo: String, fechaLimite: String, alTerminar: () -> Unit) {
        val ciclo = estado.value.cicloActual ?: return mostrarError("Primero abre un ciclo")
        val fecha = leerFecha(fechaLimite) ?: return mostrarError("La fecha límite debe tener el formato dd/mm/aaaa")
        ejecutar(alTerminar) { tareaRepositorio.crearTarea(ciclo.id, titulo, fecha) }
    }

    fun abrirCiclo(meta: String, inicio: String, fin: String, coordinadorId: String?, alTerminar: () -> Unit) {
        val fechaInicio = leerFecha(inicio) ?: return mostrarError("La fecha de inicio debe tener el formato dd/mm/aaaa")
        val fechaFin = leerFecha(fin) ?: return mostrarError("La fecha de fin debe tener el formato dd/mm/aaaa")
        if (coordinadorId == null) return mostrarError("Elige un coordinador")
        ejecutar(alTerminar) { proyectoRepositorio.abrirCiclo(proyectoId, meta, fechaInicio, fechaFin, coordinadorId) }
    }

    /** Activar la estimación usa la primera plantilla de pesos disponible. */
    fun cambiarEstimacion(activa: Boolean) {
        val proyecto = estado.value.proyecto ?: return
        val plantillaId = if (activa) {
            estado.value.plantillas.firstOrNull()?.id ?: return mostrarError("No hay plantillas de pesos")
        } else {
            null
        }
        ejecutar(alTerminar = {}) { proyectoRepositorio.configurar(proyectoId, plantillaId, proyecto.recompensasActivas) }
    }

    fun cambiarRecompensas(activas: Boolean) {
        val proyecto = estado.value.proyecto ?: return
        ejecutar(alTerminar = {}) { proyectoRepositorio.configurar(proyectoId, proyecto.plantilla?.id, activas) }
    }

    /** Solo el creador: borra el proyecto con todo su contenido. */
    fun borrarProyecto(alTerminar: () -> Unit) {
        val usuario = estado.value.usuario ?: return
        ejecutar(alTerminar) { proyectoRepositorio.borrarProyecto(proyectoId, usuario.id) }
    }

    /** Cualquier miembro menos el creador: deja el proyecto. */
    fun salirDelProyecto(alTerminar: () -> Unit) {
        val usuario = estado.value.usuario ?: return
        ejecutar(alTerminar) { proyectoRepositorio.salirDelProyecto(proyectoId, usuario.id) }
    }

    fun limpiarError() {
        error.value = null
    }

    private fun mostrarError(mensaje: String) {
        error.value = mensaje
    }

    private fun ejecutar(alTerminar: () -> Unit, accion: suspend () -> Resultado<*>) {
        viewModelScope.launch {
            when (val resultado = accion()) {
                is Resultado.Exito -> alTerminar()
                is Resultado.Error -> mostrarError(resultado.mensaje)
            }
        }
    }

    companion object {
        private val formatoEntrada = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)

        /** Convierte "dd/mm/aaaa" en fecha; devuelve null si el texto no es una fecha válida. */
        fun leerFecha(texto: String): LocalDate? = try {
            LocalDate.parse(texto.trim(), formatoEntrada)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}
