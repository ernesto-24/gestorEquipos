package com.example.gestorequipos.datos.repositorio

import androidx.room.withTransaction
import com.example.gestorequipos.datos.local.AppDatabase
import com.example.gestorequipos.datos.local.entidades.AdjuntoEntity
import com.example.gestorequipos.datos.local.entidades.EntregaEntity
import com.example.gestorequipos.datos.local.entidades.TareaEntity
import com.example.gestorequipos.modelo.Adjunto
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.Tarea
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class TareaRepositorio(private val db: AppDatabase) {

    private val tareaDao = db.tareaDao()
    private val entregaDao = db.entregaDao()

    fun tarea(id: String): Flow<Tarea?> = tareaDao.observarPorId(id).map { it?.aModelo() }

    suspend fun crearTarea(cicloId: String, titulo: String, fechaLimite: LocalDate): Resultado<String> {
        if (titulo.isBlank()) return Resultado.Error("Escribe el título de la tarea")
        val id = UUID.randomUUID().toString()
        tareaDao.insertar(
            TareaEntity(
                id = id,
                cicloId = cicloId,
                titulo = titulo.trim(),
                fechaLimite = fechaLimite,
                responsableId = null,
                pesoId = null,
                cantidadVotos = 0,
                estado = EstadoTarea.PENDIENTE,
                fueATiempo = false
            )
        )
        return Resultado.Exito(id)
    }

    /** Asigna un responsable; si la tarea estaba pendiente pasa a "en progreso". */
    suspend fun asignar(tareaId: String, usuarioId: String) = db.withTransaction {
        tareaDao.asignar(tareaId, usuarioId)
        val tarea = tareaDao.buscarPorId(tareaId)
        if (tarea?.estado == EstadoTarea.PENDIENTE) tareaDao.actualizarEstado(tareaId, EstadoTarea.EN_PROGRESO)
    }

    suspend fun votar(tareaId: String, nivelId: String) = tareaDao.registrarVoto(tareaId, nivelId)

    /** Registra una entrega: la tarea pasa a revisión y se anota si llegó antes de la fecha límite. */
    suspend fun entregar(
        tareaId: String,
        autorId: String,
        mensaje: String,
        adjuntos: List<Adjunto>,
        ahora: LocalDateTime = LocalDateTime.now()
    ): Resultado<String> {
        val tarea = tareaDao.buscarPorId(tareaId) ?: return Resultado.Error("La tarea ya no existe")
        if (mensaje.isBlank() && adjuntos.isEmpty()) return Resultado.Error("Escribe un mensaje o agrega un adjunto")
        val id = UUID.randomUUID().toString()
        db.withTransaction {
            entregaDao.insertarConAdjuntos(
                EntregaEntity(id, tareaId, autorId, mensaje.trim(), ahora, revisorId = null, aprobada = null),
                adjuntos.map { AdjuntoEntity(entregaId = id, tipo = it.tipo, contenido = it.contenido) }
            )
            tareaDao.actualizarEstado(tareaId, EstadoTarea.EN_REVISION)
            tareaDao.marcarATiempo(tareaId, !ahora.toLocalDate().isAfter(tarea.fechaLimite))
        }
        return Resultado.Exito(id)
    }

    /** Aprueba o rechaza una entrega. Nadie puede revisar su propia entrega. */
    suspend fun revisar(entregaId: String, revisorId: String, aprobada: Boolean): Resultado<Unit> {
        val entrega = entregaDao.buscarPorId(entregaId) ?: return Resultado.Error("La entrega ya no existe")
        if (entrega.autorId == revisorId) return Resultado.Error("No puedes revisar tu propia entrega")
        db.withTransaction {
            entregaDao.revisar(entregaId, revisorId, aprobada)
            tareaDao.actualizarEstado(entrega.tareaId, if (aprobada) EstadoTarea.HECHA else EstadoTarea.EN_PROGRESO)
        }
        return Resultado.Exito(Unit)
    }
}
