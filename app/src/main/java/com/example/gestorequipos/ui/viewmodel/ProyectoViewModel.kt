package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.ProyectoRepositorio
import com.example.gestorequipos.datos.repositorio.Resultado
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.datos.repositorio.TareaRepositorio
import com.example.gestorequipos.modelo.Ciclo
import com.example.gestorequipos.modelo.NivelNuevo
import com.example.gestorequipos.modelo.PlantillaPesos
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.ReglasPlantillas
import com.example.gestorequipos.modelo.Usuario
import com.example.gestorequipos.modelo.ValidacionFechas
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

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

    /** true si el usuario coordina el ciclo abierto: crea las tareas, las reparte y cierra el ciclo. */
    val esCoordinador: Boolean get() = cicloActual?.let { !it.cerrado && it.coordinador.id == usuario?.id } ?: false
}

/** Búsqueda de usuarios en el diálogo "Agregar miembro". */
data class BusquedaUiState(
    val texto: String = "",
    val buscando: Boolean = false,
    val resultados: List<Usuario> = emptyList(),
    val error: String? = null
) {
    /** true si el texto tiene al menos [MINIMO_LETRAS] letras (sin contar espacios). */
    val textoSuficiente: Boolean get() = texto.count { !it.isWhitespace() } >= MINIMO_LETRAS

    companion object {
        const val MINIMO_LETRAS = 2
    }
}

@OptIn(FlowPreview::class)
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

    private val _busqueda = MutableStateFlow(BusquedaUiState())
    val busqueda: StateFlow<BusquedaUiState> = _busqueda.asStateFlow()

    /** Lo que el usuario escribe; se busca 300 ms después de la última tecla. */
    private val textoBusqueda = MutableStateFlow("")

    init {
        viewModelScope.launch {
            // collectLatest cancela la búsqueda anterior: una respuesta vieja nunca pisa a una nueva.
            textoBusqueda.debounce(300).collectLatest { texto ->
                if (!BusquedaUiState(texto).textoSuficiente) return@collectLatest
                val resultado = proyectoRepositorio.buscarUsuarios(proyectoId, texto)
                _busqueda.update { actual ->
                    if (actual.texto != texto) return@update actual
                    when (resultado) {
                        is Resultado.Exito -> actual.copy(buscando = false, resultados = resultado.dato, error = null)
                        is Resultado.Error -> actual.copy(buscando = false, resultados = emptyList(), error = resultado.mensaje)
                    }
                }
            }
        }
    }

    /** Guarda el texto y, si tiene al menos 2 letras, busca usuarios por nombre o correo. */
    fun buscarUsuarios(texto: String) {
        _busqueda.update { actual ->
            val nuevo = actual.copy(texto = texto, error = null)
            if (nuevo.textoSuficiente) nuevo.copy(buscando = true) else nuevo.copy(buscando = false, resultados = emptyList())
        }
        textoBusqueda.value = texto
    }

    fun limpiarBusqueda() {
        _busqueda.value = BusquedaUiState()
        textoBusqueda.value = ""
    }

    /** Solo el creador: agrega al proyecto al usuario elegido en la búsqueda. */
    fun agregarMiembro(usuarioId: String, alTerminar: () -> Unit) {
        val usuario = estado.value.usuario ?: return
        ejecutar(alTerminar) { proyectoRepositorio.agregarMiembro(proyectoId, usuarioId, usuario.id) }
    }

    /** Solo el creador: saca a un miembro del proyecto. */
    fun quitarMiembro(miembroId: String, alTerminar: () -> Unit) {
        val usuario = estado.value.usuario ?: return
        ejecutar(alTerminar) { proyectoRepositorio.quitarMiembro(proyectoId, miembroId, usuario.id) }
    }

    /** Crea una tarea en el ciclo actual (solo el coordinador); el responsable es opcional. */
    fun crearTarea(titulo: String, descripcion: String, fechaLimite: String, responsableId: String?, alTerminar: () -> Unit) {
        val usuario = estado.value.usuario ?: return
        val ciclo = estado.value.cicloActual ?: return mostrarError("Primero abre un ciclo")
        val fecha = leerFecha(fechaLimite) ?: return mostrarError("La fecha límite debe tener el formato dd/mm/aaaa")
        ejecutar(alTerminar) { tareaRepositorio.crearTarea(ciclo.id, titulo, descripcion, fecha, responsableId, usuario.id) }
    }

    /** Solo el creador: abre un ciclo nuevo. */
    fun abrirCiclo(meta: String, inicio: String, fin: String, coordinadorId: String?, alTerminar: () -> Unit) {
        val usuario = estado.value.usuario ?: return
        val fechaInicio = leerFecha(inicio) ?: return mostrarError("La fecha de inicio debe tener el formato dd/mm/aaaa")
        val fechaFin = leerFecha(fin) ?: return mostrarError("La fecha de fin debe tener el formato dd/mm/aaaa")
        if (coordinadorId == null) return mostrarError("Elige un coordinador")
        ejecutar(alTerminar) { proyectoRepositorio.abrirCiclo(proyectoId, meta, fechaInicio, fechaFin, coordinadorId, usuario.id) }
    }

    /** Solo el creador: cambia al coordinador del ciclo abierto. */
    fun cambiarCoordinador(coordinadorId: String) {
        val usuario = estado.value.usuario ?: return
        val ciclo = estado.value.cicloActual ?: return
        if (ciclo.coordinador.id == coordinadorId) return
        ejecutar(alTerminar = {}) { proyectoRepositorio.cambiarCoordinador(ciclo.id, coordinadorId, usuario.id) }
    }

    /** Al activar la estimación sin plantilla se usa la de la app (o, si no hay, la primera). */
    fun cambiarEstimacion(activa: Boolean) {
        val proyecto = estado.value.proyecto ?: return
        val usuario = estado.value.usuario ?: return
        val plantillaId = if (activa) {
            val plantillas = estado.value.plantillas
            proyecto.plantilla?.id
                ?: (plantillas.firstOrNull { it.esDeLaApp } ?: plantillas.firstOrNull())?.id
                ?: return mostrarError("No hay plantillas de pesos")
        } else {
            null
        }
        ejecutar(alTerminar = {}) { proyectoRepositorio.configurar(proyectoId, plantillaId, proyecto.recompensasActivas, usuario.id) }
    }

    /** Solo el creador: cambia la plantilla de pesos del proyecto. */
    fun elegirPlantilla(plantillaId: String, alTerminar: () -> Unit) {
        val proyecto = estado.value.proyecto ?: return
        val usuario = estado.value.usuario ?: return
        ejecutar(alTerminar) { proyectoRepositorio.configurar(proyectoId, plantillaId, proyecto.recompensasActivas, usuario.id) }
    }

    /** Crea una plantilla; [filas] son (etiqueta, valor) tal como se escribieron. */
    fun crearPlantilla(nombre: String, filas: List<Pair<String, String>>, alTerminar: () -> Unit) {
        val usuario = estado.value.usuario ?: return
        limpiarError()
        val niveles = filas
            .filterNot { (etiqueta, valor) -> etiqueta.isBlank() && valor.isBlank() }
            .map { (etiqueta, valor) ->
                val numero = ReglasPlantillas.leerValor(valor) ?: return mostrarError(
                    "El valor de «${etiqueta.trim()}» debe ser un número entero del 1 al 100"
                )
                NivelNuevo(etiqueta, numero)
            }
        ejecutar(alTerminar) { proyectoRepositorio.crearPlantilla(nombre, niveles, usuario.id) }
    }

    /** Borra una plantilla creada por el usuario de la sesión. */
    fun borrarPlantilla(plantillaId: String) {
        val usuario = estado.value.usuario ?: return
        limpiarError()
        ejecutar(alTerminar = {}) { proyectoRepositorio.borrarPlantilla(plantillaId, usuario.id) }
    }

    fun cambiarRecompensas(activas: Boolean) {
        val proyecto = estado.value.proyecto ?: return
        val usuario = estado.value.usuario ?: return
        ejecutar(alTerminar = {}) { proyectoRepositorio.configurar(proyectoId, proyecto.plantilla?.id, activas, usuario.id) }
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
        /** Convierte "dd/mm/aaaa" (o "d/m/aaaa") en fecha; null si no es una fecha válida. Ver [ValidacionFechas]. */
        fun leerFecha(texto: String): LocalDate? = ValidacionFechas.leerFecha(texto)
    }
}
