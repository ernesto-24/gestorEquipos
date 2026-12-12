package com.example.gestorequipos.datos.repositorio

import androidx.annotation.Keep
import com.example.gestorequipos.datos.local.AppDatabase
import com.example.gestorequipos.datos.remoto.BaseDatosNube
import com.example.gestorequipos.datos.remoto.Sentencia
import com.example.gestorequipos.modelo.Adjunto
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.Tarea
import com.example.gestorequipos.modelo.ValidacionFechas
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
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

    suspend fun crearTarea(cicloId: String, titulo: String, fechaLimite: LocalDate): Resultado<String> = enLaNube {
        if (titulo.isBlank()) return Resultado.Error("Escribe el título de la tarea")
        val ciclo = nube.consultar<FilaRangoCiclo>("SELECT inicio, fin, cerrado FROM ciclos WHERE id = ?", cicloId)
            .firstOrNull() ?: return Resultado.Error("El ciclo ya no existe")
        if (ciclo.cerrado == 1) return Resultado.Error("El ciclo ya está cerrado")
        val inicio = leerFecha(ciclo.inicio) ?: return Resultado.Error("El ciclo ya no existe")
        val fin = leerFecha(ciclo.fin) ?: return Resultado.Error("El ciclo ya no existe")
        ValidacionFechas.validarFechaLimite(fechaLimite, inicio, fin, hoy())?.let { return Resultado.Error(it) }
        val id = UUID.randomUUID().toString()
        nube.ejecutar(
            "INSERT INTO tareas (id, ciclo_id, titulo, fecha_limite, responsable_id, estado, fue_a_tiempo) " +
                "VALUES (?, ?, ?, ?, NULL, ?, 0)",
            id, cicloId, titulo.trim(), fechaLimite, EstadoTarea.PENDIENTE
        )
        sincronizador.sincronizar()
        Resultado.Exito(id)
    }

    /** Asigna un responsable; si la tarea estaba pendiente pasa a "en progreso". */
    suspend fun asignar(tareaId: String, usuarioId: String): Resultado<Unit> = enLaNube {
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
        adjuntos: List<Adjunto>,
        ahora: LocalDateTime = LocalDateTime.now()
    ): Resultado<String> = enLaNube {
        if (mensaje.isBlank() && adjuntos.isEmpty()) return Resultado.Error("Escribe un mensaje o agrega un adjunto")
        val fechaLimite = nube.consultar<FilaFechaLimite>("SELECT fecha_limite AS fechaLimite FROM tareas WHERE id = ?", tareaId)
            .firstOrNull()?.let { leerFecha(it.fechaLimite) }
            ?: return Resultado.Error("La tarea ya no existe")
        val id = UUID.randomUUID().toString()
        nube.ejecutar(
            Sentencia(
                "INSERT INTO entregas (id, tarea_id, autor_id, mensaje, fecha, revisor_id, aprobada) VALUES (?, ?, ?, ?, ?, NULL, NULL)",
                id, tareaId, autorId, mensaje.trim(), ahora.withNano(0)
            ),
            *adjuntos.map { adjunto ->
                Sentencia(
                    "INSERT INTO adjuntos (id, entrega_id, tipo, contenido, archivo_id) VALUES (?, ?, ?, ?, NULL)",
                    UUID.randomUUID().toString(), id, adjunto.tipo, adjunto.contenido
                )
            }.toTypedArray(),
            Sentencia(
                "UPDATE tareas SET estado = ?, fue_a_tiempo = ? WHERE id = ?",
                EstadoTarea.EN_REVISION, !ahora.toLocalDate().isAfter(fechaLimite), tareaId
            )
        )
        sincronizador.sincronizar()
        Resultado.Exito(id)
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

    private fun leerFecha(texto: String): LocalDate? = try {
        LocalDate.parse(texto)
    } catch (_: DateTimeParseException) {
        null
    }
}

@Keep
private data class FilaFechaLimite(val fechaLimite: String)

/** Fechas ISO del ciclo, tal como vienen de la nube. */
@Keep
private data class FilaRangoCiclo(val inicio: String, val fin: String, val cerrado: Int)

@Keep
private data class FilaEntrega(val tareaId: String, val autorId: String)
