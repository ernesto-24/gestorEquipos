package com.example.gestorequipos.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.local.ArchivosLocales
import com.example.gestorequipos.datos.repositorio.ProyectoRepositorio
import com.example.gestorequipos.datos.repositorio.Resultado
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.datos.repositorio.TareaRepositorio
import com.example.gestorequipos.modelo.Adjunto
import com.example.gestorequipos.modelo.AdjuntoNuevo
import com.example.gestorequipos.modelo.ArchivoParaAbrir
import com.example.gestorequipos.modelo.Ciclo
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.ReglasAdjuntos
import com.example.gestorequipos.modelo.Tarea
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class TareaUiState(
    val tarea: Tarea? = null,
    /** El proyecto de la tarea: de aquí salen los miembros y la plantilla de pesos. */
    val proyecto: Proyecto? = null,
    val usuario: Usuario? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val adjuntos: EstadoAdjuntos = EstadoAdjuntos()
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

/** Todo lo de adjuntos: el borrador de la entrega y la descarga de archivos. */
data class EstadoAdjuntos(
    /** Borrador de la entrega: lo agregado y todavía no enviado. */
    val nuevos: List<AdjuntoNuevo> = emptyList(),
    val leyendoArchivo: Boolean = false,
    /** Id del archivo que se está descargando. */
    val descargandoId: String? = null,
    /** Evento: la pantalla lo abre con otra app y llama a [TareaViewModel.archivoAbierto]. */
    val paraAbrir: ArchivoParaAbrir? = null
)

class TareaViewModel(
    private val tareaId: String,
    proyectoId: String,
    private val tareaRepositorio: TareaRepositorio,
    proyectoRepositorio: ProyectoRepositorio,
    sesionRepositorio: SesionRepositorio,
    private val archivosLocales: ArchivosLocales
) : ViewModel() {

    private val error = MutableStateFlow<String?>(null)
    private val adjuntos = MutableStateFlow(EstadoAdjuntos())

    val estado: StateFlow<TareaUiState> = combine(
        tareaRepositorio.tarea(tareaId),
        proyectoRepositorio.proyecto(proyectoId),
        sesionRepositorio.usuarioActual,
        error,
        adjuntos
    ) { tarea, proyecto, usuario, error, adjuntos ->
        TareaUiState(tarea, proyecto, usuario, cargando = false, error = error, adjuntos = adjuntos)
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

    /** Lee el archivo elegido en el selector del sistema y lo suma al borrador. */
    fun agregarArchivo(uri: Uri) {
        if (adjuntos.value.leyendoArchivo) return
        adjuntos.update { it.copy(leyendoArchivo = true) }
        viewModelScope.launch {
            when (val resultado = archivosLocales.leer(uri, adjuntos.value.nuevos)) {
                is Resultado.Exito -> {
                    error.value = null
                    adjuntos.update { it.copy(nuevos = it.nuevos + resultado.dato) }
                }
                is Resultado.Error -> error.value = resultado.mensaje
            }
            adjuntos.update { it.copy(leyendoArchivo = false) }
        }
    }

    /** Suma un enlace al borrador; false (con error) si no es válido. */
    fun agregarEnlace(texto: String): Boolean {
        val url = ReglasAdjuntos.normalizarEnlace(texto)
        if (url == null) {
            error.value = "Escribe un enlace válido, por ejemplo github.com/equipo"
            return false
        }
        error.value = null
        adjuntos.update { it.copy(nuevos = it.nuevos + AdjuntoNuevo.Enlace(url)) }
        return true
    }

    /** Suma una nota al borrador; false si está vacía. */
    fun agregarNota(texto: String): Boolean {
        if (texto.isBlank()) {
            error.value = "Escribe el texto de la nota"
            return false
        }
        error.value = null
        adjuntos.update { it.copy(nuevos = it.nuevos + AdjuntoNuevo.Nota(texto.trim())) }
        return true
    }

    fun quitarAdjunto(indice: Int) {
        adjuntos.update { estado ->
            estado.copy(nuevos = estado.nuevos.filterIndexed { i, _ -> i != indice })
        }
    }

    /** Se cierra el diálogo sin enviar: se pierde lo agregado. */
    fun descartarBorrador() {
        adjuntos.update { it.copy(nuevos = emptyList()) }
    }

    fun entregar(mensaje: String, alTerminar: () -> Unit) {
        val autor = estado.value.usuario ?: return
        val nuevos = adjuntos.value.nuevos
        ejecutar(alTerminar = {
            adjuntos.update { it.copy(nuevos = emptyList()) }
            alTerminar()
        }) { tareaRepositorio.entregar(tareaId, autor.id, mensaje, nuevos) }
    }

    fun revisar(entregaId: String, aprobada: Boolean) {
        val revisor = estado.value.usuario ?: return
        ejecutar(alTerminar = {}) { tareaRepositorio.revisar(entregaId, revisor.id, aprobada) }
    }

    /** Descarga el archivo (o lo toma de la caché) y pide a la pantalla que lo abra. */
    fun abrirArchivo(adjunto: Adjunto) {
        val archivoId = adjunto.archivoId
        if (archivoId == null) {
            error.value = "Este archivo es de una versión anterior y no se puede abrir"
            return
        }
        if (adjuntos.value.descargandoId != null) return
        viewModelScope.launch {
            // Si ya se descargó antes, se abre al instante (también sin internet).
            archivosLocales.buscarEnCache(archivoId)?.let { guardado ->
                adjuntos.update { it.copy(paraAbrir = guardado) }
                return@launch
            }
            // Se vuelve a mirar: otro toque pudo empezar la descarga mientras se buscaba en la caché.
            if (adjuntos.value.descargandoId != null) return@launch
            adjuntos.update { it.copy(descargandoId = archivoId) }
            try {
                when (val resultado = tareaRepositorio.descargarArchivo(archivoId)) {
                    is Resultado.Exito -> {
                        val uri = archivosLocales.guardarEnCache(archivoId, resultado.dato)
                        adjuntos.update { it.copy(paraAbrir = ArchivoParaAbrir(uri, resultado.dato.tipoMime)) }
                    }
                    is Resultado.Error -> error.value = resultado.mensaje
                }
            } catch (_: IOException) {
                error.value = "No se pudo guardar el archivo en el teléfono"
            } finally {
                adjuntos.update { it.copy(descargandoId = null) }
            }
        }
    }

    /** La pantalla ya abrió (o intentó abrir) el archivo. */
    fun archivoAbierto() {
        adjuntos.update { it.copy(paraAbrir = null) }
    }

    /** Errores de la pantalla (por ejemplo, que no haya app para abrir algo). */
    fun mostrarError(mensaje: String) {
        error.value = mensaje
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
