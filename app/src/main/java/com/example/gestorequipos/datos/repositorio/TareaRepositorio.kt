package com.example.gestorequipos.datos.repositorio

import androidx.annotation.Keep
import com.example.gestorequipos.datos.local.AppDatabase
import com.example.gestorequipos.datos.remoto.BaseDatosNube
import com.example.gestorequipos.datos.remoto.Sentencia
import com.example.gestorequipos.modelo.AdjuntoNuevo
import com.example.gestorequipos.modelo.ArchivoDescargado
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.ReglasAdjuntos
import com.example.gestorequipos.modelo.Tarea
import com.example.gestorequipos.modelo.TipoAdjunto
import com.example.gestorequipos.modelo.ValidacionFechas
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import java.util.Base64
import java.util.UUID

/** Tareas, votos y entregas en la nube (SQLite Cloud). Se leen de Room, como en [ProyectoRepositorio]. */
class TareaRepositorio(
    private val db: AppDatabase,
    private val nube: BaseDatosNube,
    private val sincronizador: SincronizadorNube,
    private val hoy: () -> LocalDate = LocalDate::now
) {

    fun tarea(id: String): Flow<Tarea?> =
        sincronizador.mientrasSeObserva(db.tareaDao().observarPorId(id)).map { it?.aModelo() }

    /**
     * Crea una tarea en el ciclo. Solo puede hacerlo el coordinador del ciclo; si elige un
     * responsable, la tarea nace "en progreso". La descripción es opcional.
     */
    suspend fun crearTarea(
        cicloId: String,
        titulo: String,
        descripcion: String,
        fechaLimite: LocalDate,
        responsableId: String?,
        solicitanteId: String
    ): Resultado<String> = enLaNube {
        if (titulo.isBlank()) return Resultado.Error("Escribe el título de la tarea")
        val descripcionLimpia = descripcion.trim()
        if (descripcionLimpia.length > MAXIMO_DESCRIPCION) {
            return Resultado.Error("La descripción puede tener hasta $MAXIMO_DESCRIPCION caracteres")
        }
        val ciclo = nube.consultar<FilaRangoCiclo>(
            "SELECT inicio, fin, cerrado, coordinador_id AS coordinadorId, proyecto_id AS proyectoId " +
                "FROM ciclos WHERE id = ?",
            cicloId
        ).firstOrNull() ?: return Resultado.Error("El ciclo ya no existe")
        if (ciclo.coordinadorId != solicitanteId) return Resultado.Error("Solo el coordinador del ciclo puede crear tareas")
        if (ciclo.cerrado == 1) return Resultado.Error("El ciclo ya está cerrado")
        val inicio = leerFecha(ciclo.inicio) ?: return Resultado.Error("El ciclo ya no existe")
        val fin = leerFecha(ciclo.fin) ?: return Resultado.Error("El ciclo ya no existe")
        ValidacionFechas.validarFechaLimite(fechaLimite, inicio, fin, hoy())?.let { return Resultado.Error(it) }
        if (responsableId != null && !esMiembro(ciclo.proyectoId, responsableId)) {
            return Resultado.Error(RESPONSABLE_NO_MIEMBRO)
        }
        val id = UUID.randomUUID().toString()
        nube.ejecutar(
            "INSERT INTO tareas (id, ciclo_id, titulo, descripcion, fecha_limite, responsable_id, estado, fue_a_tiempo) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, 0)",
            id, cicloId, titulo.trim(), descripcionLimpia, fechaLimite, responsableId,
            if (responsableId != null) EstadoTarea.EN_PROGRESO else EstadoTarea.PENDIENTE
        )
        sincronizador.sincronizar()
        Resultado.Exito(id)
    }

    /**
     * Asigna un responsable; si la tarea estaba pendiente pasa a "en progreso".
     * Solo puede hacerlo el coordinador del ciclo de la tarea.
     */
    suspend fun asignar(tareaId: String, usuarioId: String, solicitanteId: String): Resultado<Unit> = enLaNube {
        val fila = nube.consultar<FilaTareaYCiclo>(
            "SELECT t.estado AS estado, c.coordinador_id AS coordinadorId, c.cerrado AS cerrado, " +
                "c.proyecto_id AS proyectoId FROM tareas t JOIN ciclos c ON c.id = t.ciclo_id WHERE t.id = ?",
            tareaId
        ).firstOrNull() ?: return Resultado.Error("La tarea ya no existe")
        if (fila.coordinadorId != solicitanteId) return Resultado.Error("Solo el coordinador del ciclo puede asignar tareas")
        if (fila.cerrado == 1) return Resultado.Error("El ciclo ya está cerrado")
        if (fila.estado == EstadoTarea.HECHA.name) return Resultado.Error("La tarea ya está hecha")
        if (!esMiembro(fila.proyectoId, usuarioId)) return Resultado.Error(RESPONSABLE_NO_MIEMBRO)
        nube.ejecutar(
            "UPDATE tareas SET responsable_id = ?, " +
                "estado = CASE WHEN estado = 'PENDIENTE' THEN 'EN_PROGRESO' ELSE estado END WHERE id = ?",
            usuarioId, tareaId
        )
        sincronizador.sincronizar()
        Resultado.Exito(Unit)
    }

    /** Un voto por persona: si ya votó, se cambia su voto. El peso de la tarea es el nivel más votado. */
    suspend fun votar(tareaId: String, usuarioId: String, nivelId: String): Resultado<Unit> = enLaNube {
        val nivelValido = nube.consultar<ConteoNiveles>(
            "SELECT COUNT(*) AS n FROM tareas t " +
                "JOIN ciclos c ON c.id = t.ciclo_id " +
                "JOIN proyectos p ON p.id = c.proyecto_id " +
                "JOIN niveles_peso n ON n.plantilla_id = p.plantilla_id " +
                "WHERE t.id = ? AND n.id = ?",
            tareaId, nivelId
        ).firstOrNull()?.n ?: 0
        if (nivelValido == 0) {
            return Resultado.Error("Ese nivel no es de la plantilla del proyecto (quizá la cambiaron: vuelve a intentarlo)")
        }
        nube.ejecutar(
            "INSERT INTO votos (tarea_id, usuario_id, nivel_id) VALUES (?, ?, ?) " +
                "ON CONFLICT (tarea_id, usuario_id) DO UPDATE SET nivel_id = excluded.nivel_id",
            tareaId, usuarioId, nivelId
        )
        sincronizador.sincronizar()
        Resultado.Exito(Unit)
    }

    /** Registra una entrega: la tarea pasa a revisión y se anota si llegó antes de la fecha límite. */
    suspend fun entregar(
        tareaId: String,
        autorId: String,
        mensaje: String,
        adjuntos: List<AdjuntoNuevo>,
        ahora: LocalDateTime = LocalDateTime.now()
    ): Resultado<String> = enLaNube {
        if (mensaje.isBlank() && adjuntos.isEmpty()) return Resultado.Error("Escribe un mensaje o agrega un adjunto")
        // Se revalida aquí: el borrador pudo armarse con reglas viejas o saltarse la pantalla.
        val revisados = mutableListOf<AdjuntoNuevo>()
        for (adjunto in adjuntos) {
            when (adjunto) {
                is AdjuntoNuevo.Archivo -> ReglasAdjuntos.validarArchivo(adjunto.tamano.toLong(), revisados)
                    ?.let { return Resultado.Error(it) }
                is AdjuntoNuevo.Enlace -> if (ReglasAdjuntos.normalizarEnlace(adjunto.url) == null) {
                    return Resultado.Error("El enlace «${adjunto.url}» no es válido")
                }
                is AdjuntoNuevo.Nota -> Unit
            }
            revisados += adjunto
        }
        val fechaLimite = nube.consultar<FilaFechaLimite>("SELECT fecha_limite AS fechaLimite FROM tareas WHERE id = ?", tareaId)
            .firstOrNull()?.let { leerFecha(it.fechaLimite) }
            ?: return Resultado.Error("La tarea ya no existe")
        val id = UUID.randomUUID().toString()
        nube.ejecutar(
            Sentencia(
                "INSERT INTO entregas (id, tarea_id, autor_id, mensaje, fecha, revisor_id, aprobada) VALUES (?, ?, ?, ?, ?, NULL, NULL)",
                id, tareaId, autorId, mensaje.trim(), ahora.withNano(0)
            ),
            *sentenciasDeAdjuntos(id, adjuntos) { UUID.randomUUID().toString() }.toTypedArray(),
            Sentencia(
                "UPDATE tareas SET estado = ?, fue_a_tiempo = ? WHERE id = ?",
                EstadoTarea.EN_REVISION, !ahora.toLocalDate().isAfter(fechaLimite), tareaId
            )
        )
        sincronizador.sincronizar()
        Resultado.Exito(id)
    }

    /** Baja de la nube el contenido de un archivo adjunto (solo cuando alguien lo toca). */
    suspend fun descargarArchivo(archivoId: String): Resultado<ArchivoDescargado> = enLaNube {
        val fila = nube.consultar<FilaArchivo>(
            "SELECT nombre, tipo_mime AS tipoMime, datos FROM archivos WHERE id = ?", archivoId
        ).firstOrNull() ?: return Resultado.Error("El archivo ya no está disponible")
        val bytes = try {
            Base64.getDecoder().decode(fila.datos)
        } catch (_: IllegalArgumentException) {
            return Resultado.Error("El archivo ya no está disponible")
        }
        Resultado.Exito(ArchivoDescargado(fila.nombre, fila.tipoMime, bytes))
    }

    /** Aprueba o rechaza una entrega. Nadie puede revisar su propia entrega. */
    suspend fun revisar(entregaId: String, revisorId: String, aprobada: Boolean): Resultado<Unit> = enLaNube {
        val entrega = nube.consultar<FilaEntrega>(
            "SELECT tarea_id AS tareaId, autor_id AS autorId FROM entregas WHERE id = ?", entregaId
        ).firstOrNull() ?: return Resultado.Error("La entrega ya no existe")
        if (entrega.autorId == revisorId) return Resultado.Error("No puedes revisar tu propia entrega")
        nube.ejecutar(
            Sentencia("UPDATE entregas SET revisor_id = ?, aprobada = ? WHERE id = ?", revisorId, aprobada, entregaId),
            Sentencia(
                "UPDATE tareas SET estado = ? WHERE id = ?",
                if (aprobada) EstadoTarea.HECHA else EstadoTarea.EN_PROGRESO, entrega.tareaId
            )
        )
        sincronizador.sincronizar()
        Resultado.Exito(Unit)
    }

    private suspend fun esMiembro(proyectoId: String, usuarioId: String): Boolean =
        (nube.consultar<ConteoMiembros>(
            "SELECT COUNT(*) AS n FROM miembros WHERE proyecto_id = ? AND usuario_id = ?", proyectoId, usuarioId
        ).firstOrNull()?.n ?: 0) > 0

    private fun leerFecha(texto: String): LocalDate? = try {
        LocalDate.parse(texto)
    } catch (_: DateTimeParseException) {
        null
    }

    companion object {
        /**
         * Los INSERT de los adjuntos de una entrega: por cada archivo, su fila en `archivos` (en Base64)
         * y su adjunto ARCHIVO; los enlaces van normalizados y las notas tal cual, sin archivo.
         */
        fun sentenciasDeAdjuntos(
            entregaId: String,
            adjuntos: List<AdjuntoNuevo>,
            nuevoId: () -> String
        ): List<Sentencia> = adjuntos.flatMap { adjunto ->
            val insertarAdjunto = "INSERT INTO adjuntos (id, entrega_id, tipo, contenido, archivo_id) VALUES (?, ?, ?, ?, ?)"
            when (adjunto) {
                is AdjuntoNuevo.Archivo -> {
                    val archivoId = nuevoId()
                    listOf(
                        Sentencia(
                            "INSERT INTO archivos (id, nombre, tipo_mime, tamano, datos) VALUES (?, ?, ?, ?, ?)",
                            archivoId, adjunto.nombre, adjunto.tipoMime, adjunto.tamano,
                            Base64.getEncoder().encodeToString(adjunto.bytes)
                        ),
                        Sentencia(insertarAdjunto, nuevoId(), entregaId, TipoAdjunto.ARCHIVO, adjunto.nombre, archivoId)
                    )
                }
                is AdjuntoNuevo.Enlace -> listOf(
                    Sentencia(
                        insertarAdjunto, nuevoId(), entregaId, TipoAdjunto.ENLACE,
                        ReglasAdjuntos.normalizarEnlace(adjunto.url) ?: adjunto.url.trim(), null
                    )
                )
                is AdjuntoNuevo.Nota -> listOf(
                    Sentencia(insertarAdjunto, nuevoId(), entregaId, TipoAdjunto.NOTA, adjunto.texto.trim(), null)
                )
            }
        }
    }
}

@Keep
private data class FilaArchivo(val nombre: String, val tipoMime: String, val datos: String)

@Keep
private data class FilaFechaLimite(val fechaLimite: String)

/** Fechas ISO del ciclo, tal como vienen de la nube, con su coordinador y su proyecto. */
@Keep
private data class FilaRangoCiclo(
    val inicio: String,
    val fin: String,
    val cerrado: Int,
    val coordinadorId: String,
    val proyectoId: String
)

@Keep
private data class FilaTareaYCiclo(val estado: String, val coordinadorId: String, val cerrado: Int, val proyectoId: String)

@Keep
private data class FilaEntrega(val tareaId: String, val autorId: String)

@Keep
private data class ConteoMiembros(val n: Int)

@Keep
private data class ConteoNiveles(val n: Int)

private const val RESPONSABLE_NO_MIEMBRO = "El responsable tiene que ser miembro del proyecto"

/** Largo máximo de la descripción de una tarea. */
private const val MAXIMO_DESCRIPCION = 1000
