package com.example.gestorequipos.datos.repositorio

import androidx.room.withTransaction
import com.example.gestorequipos.datos.local.AppDatabase
import com.example.gestorequipos.datos.local.entidades.CicloEntity
import com.example.gestorequipos.datos.local.entidades.MiembroEntity
import com.example.gestorequipos.datos.local.entidades.ProyectoEntity
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.InformeContribucion
import com.example.gestorequipos.modelo.PlantillaPesos
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

class ProyectoRepositorio(private val db: AppDatabase) {

    private val proyectoDao = db.proyectoDao()
    private val cicloDao = db.cicloDao()

    fun misProyectos(usuarioId: String): Flow<List<Proyecto>> =
        proyectoDao.observarDeUsuario(usuarioId).map { lista -> lista.map { it.aModelo() } }

    fun proyecto(id: String): Flow<Proyecto?> =
        proyectoDao.observarPorId(id).map { it?.aModelo() }

    fun plantillas(): Flow<List<PlantillaPesos>> =
        db.plantillaDao().observarTodas().map { lista -> lista.map { it.aModelo() } }

    fun informe(proyectoId: String): Flow<List<InformeContribucion>> =
        proyecto(proyectoId).map { it?.let(CalculadoraInforme::calcular).orEmpty() }

    suspend fun crearProyecto(nombre: String, creador: Usuario): Resultado<String> {
        if (nombre.isBlank()) return Resultado.Error("Escribe un nombre para el proyecto")
        val maximo = creador.plan.maxProyectos
        if (maximo != null && proyectoDao.contarCreadosPor(creador.id) >= maximo) {
            return Resultado.Error("El plan gratis permite $maximo proyectos. Hazte Premium para crear más.")
        }
        val id = UUID.randomUUID().toString()
        db.withTransaction {
            proyectoDao.insertar(ProyectoEntity(id, nombre.trim(), creador.id, plantillaId = null, recompensasActivas = false))
            proyectoDao.insertarMiembros(listOf(MiembroEntity(id, creador.id)))
        }
        return Resultado.Exito(id)
    }

    suspend fun agregarMiembro(proyectoId: String, correo: String): Resultado<Usuario> {
        val usuario = db.usuarioDao().buscarPorCorreo(correo.trim().lowercase())
            ?: return Resultado.Error("No hay ningún usuario con ese correo")
        proyectoDao.insertarMiembros(listOf(MiembroEntity(proyectoId, usuario.id)))
        return Resultado.Exito(usuario.aModelo())
    }

    suspend fun configurar(proyectoId: String, plantillaId: String?, recompensasActivas: Boolean) =
        proyectoDao.actualizarConfiguracion(proyectoId, plantillaId, recompensasActivas)

    suspend fun abrirCiclo(
        proyectoId: String,
        meta: String,
        inicio: LocalDate,
        fin: LocalDate,
        coordinadorId: String
    ): Resultado<String> {
        if (meta.isBlank()) return Resultado.Error("Escribe la meta del ciclo")
        if (fin.isBefore(inicio)) return Resultado.Error("La fecha de fin no puede ser antes del inicio")
        val id = UUID.randomUUID().toString()
        cicloDao.insertar(CicloEntity(id, proyectoId, meta.trim(), inicio, fin, coordinadorId, cerrado = false, metaCumplida = false))
        return Resultado.Exito(id)
    }

    /** Cierra el ciclo; la meta se cumple si tiene tareas y todas están HECHAS. */
    suspend fun cerrarCiclo(cicloId: String) {
        val tareas = db.tareaDao().deCiclo(cicloId)
        cicloDao.cerrar(cicloId, metaCumplida = tareas.isNotEmpty() && tareas.all { it.estado == EstadoTarea.HECHA })
    }
}
