package com.example.gestorequipos.datos.repositorio

import androidx.annotation.Keep
import com.example.gestorequipos.datos.local.AppDatabase
import com.example.gestorequipos.datos.remoto.BaseDatosNube
import com.example.gestorequipos.datos.remoto.Sentencia
import com.example.gestorequipos.datos.remoto.UsuariosNube
import com.example.gestorequipos.modelo.InformeContribucion
import com.example.gestorequipos.modelo.NivelNuevo
import com.example.gestorequipos.modelo.PlantillaPesos
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.ReglasPlantillas
import com.example.gestorequipos.modelo.Usuario
import com.example.gestorequipos.modelo.ValidacionFechas
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/**
 * Proyectos guardados en la nube (SQLite Cloud) y compartidos entre sus miembros.
 * Se leen de Room, que [SincronizadorNube] mantiene igual que la nube; los cambios se escriben
 * en la nube y después se sincroniza, así se ven enseguida.
 */
class ProyectoRepositorio(
    private val db: AppDatabase,
    private val nube: BaseDatosNube,
    private val sincronizador: SincronizadorNube,
    private val usuariosNube: UsuariosNube,
    private val hoy: () -> LocalDate = LocalDate::now
) {

    private val proyectoDao = db.proyectoDao()

    fun misProyectos(usuarioId: String): Flow<List<Proyecto>> =
        sincronizador.mientrasSeObserva(proyectoDao.observarDeUsuario(usuarioId))
            .map { lista -> lista.map { it.aModelo() } }

    fun proyecto(id: String): Flow<Proyecto?> =
        sincronizador.mientrasSeObserva(proyectoDao.observarPorId(id)).map { it?.aModelo() }

    fun plantillas(): Flow<List<PlantillaPesos>> =
        db.plantillaDao().observarTodas().map { lista -> lista.map { it.aModelo() } }

    fun informe(proyectoId: String): Flow<List<InformeContribucion>> =
        proyecto(proyectoId).map { it?.let(CalculadoraInforme::calcular).orEmpty() }

    suspend fun crearProyecto(nombre: String, creador: Usuario): Resultado<String> = enLaNube {
        if (nombre.isBlank()) return Resultado.Error("Escribe un nombre para el proyecto")
        val maximo = creador.plan.maxProyectos
        if (maximo != null && contar("SELECT COUNT(*) AS n FROM proyectos WHERE creador_id = ?", creador.id) >= maximo) {
            return Resultado.Error("El plan gratis permite $maximo proyectos. Hazte Premium para crear más.")
        }
        val id = UUID.randomUUID().toString()
        nube.ejecutar(
            Sentencia(
                "INSERT INTO proyectos (id, nombre, creador_id, plantilla_id, recompensas_activas, creado_en) " +
                    "VALUES (?, ?, ?, NULL, 0, ?)",
                id, nombre.trim(), creador.id, hoy()
            ),
            Sentencia("INSERT INTO miembros (proyecto_id, usuario_id) VALUES (?, ?)", id, creador.id)
        )
        sincronizador.sincronizar()
        Resultado.Exito(id)
    }

    /** Usuarios de la app que coinciden con [texto] (nombre o correo) y aún no son miembros del proyecto. */
    suspend fun buscarUsuarios(proyectoId: String, texto: String): Resultado<List<Usuario>> = enLaNube {
        Resultado.Exito(usuariosNube.buscar(texto, proyectoId).map { it.aEntidad().aModelo() })
    }

    /** Agrega al proyecto al usuario [usuarioId]. Solo puede hacerlo el creador. */
    suspend fun agregarMiembro(proyectoId: String, usuarioId: String, solicitanteId: String): Resultado<Unit> = enLaNube {
        if (creadorDe(proyectoId) != solicitanteId) return Resultado.Error("Solo el creador puede agregar miembros")
        nube.ejecutar("INSERT OR IGNORE INTO miembros (proyecto_id, usuario_id) VALUES (?, ?)", proyectoId, usuarioId)
        sincronizador.sincronizar()
        Resultado.Exito(Unit)
    }

    /** Saca del proyecto a [miembroId]; sus tareas quedan sin responsable. Solo puede hacerlo el creador. */
    suspend fun quitarMiembro(proyectoId: String, miembroId: String, solicitanteId: String): Resultado<Unit> = enLaNube {
        if (creadorDe(proyectoId) != solicitanteId) return Resultado.Error("Solo el creador puede quitar miembros")
        if (miembroId == solicitanteId) return Resultado.Error("No puedes quitarte a ti mismo: puedes borrar el proyecto")
        if (coordinaCicloAbierto(proyectoId, miembroId)) {
            return Resultado.Error("Coordina el ciclo abierto: primero cambia al coordinador")
        }
        nube.ejecutar(*sentenciasParaQuitar(proyectoId, miembroId))
        sincronizador.sincronizar()
        Resultado.Exito(Unit)
    }

    /** Cambia la plantilla de pesos y las recompensas. Solo puede hacerlo el creador. */
    suspend fun configurar(
        proyectoId: String,
        plantillaId: String?,
        recompensasActivas: Boolean,
        solicitanteId: String
    ): Resultado<Unit> = enLaNube {
        if (creadorDe(proyectoId) != solicitanteId) {
            return Resultado.Error("Solo el creador puede cambiar la configuración del proyecto")
        }
        if (plantillaId != null && contar("SELECT COUNT(*) AS n FROM plantillas WHERE id = ?", plantillaId) == 0) {
            return Resultado.Error("La plantilla ya no existe")
        }
        nube.ejecutar(
            "UPDATE proyectos SET plantilla_id = ?, recompensas_activas = ? WHERE id = ?",
            plantillaId, recompensasActivas, proyectoId
        )
        sincronizador.sincronizar()
        Resultado.Exito(Unit)
    }

    /** Crea una plantilla global de pesos. Puede hacerlo cualquier usuario. */
    suspend fun crearPlantilla(nombre: String, niveles: List<NivelNuevo>, creadorId: String): Resultado<String> = enLaNube {
        ReglasPlantillas.validar(nombre, niveles)?.let { return Resultado.Error(it) }
        val nombreLimpio = nombre.trim()
        // Se compara aquí porque lower() de SQLite no convierte letras como «Á» o «Ñ».
        val nombres = nube.consultar<FilaNombre>("SELECT nombre FROM plantillas")
        if (nombres.any { it.nombre.trim().equals(nombreLimpio, ignoreCase = true) }) {
            return Resultado.Error("Ya existe una plantilla con ese nombre")
        }
        val id = UUID.randomUUID().toString()
        val sentencias = mutableListOf(
            Sentencia("INSERT INTO plantillas (id, nombre, creador_id) VALUES (?, ?, ?)", id, nombreLimpio, creadorId)
        )
        ReglasPlantillas.ordenar(niveles).forEachIndexed { orden, nivel ->
            sentencias += Sentencia(
                "INSERT INTO niveles_peso (id, plantilla_id, etiqueta, valor, orden) VALUES (?, ?, ?, ?, ?)",
                UUID.randomUUID().toString(), id, nivel.etiqueta, nivel.valor, orden
            )
        }
        nube.ejecutar(*sentencias.toTypedArray())
        sincronizador.sincronizar()
        Resultado.Exito(id)
    }

    /** Borra una plantilla que ningún proyecto use. Solo puede hacerlo quien la creó. */
    suspend fun borrarPlantilla(plantillaId: String, solicitanteId: String): Resultado<Unit> = enLaNube {
        val plantilla = nube.consultar<FilaCreadorPlantilla>(
            "SELECT creador_id AS creadorId FROM plantillas WHERE id = ?", plantillaId
        ).firstOrNull() ?: return Resultado.Exito(Unit) // ya no existe
        if (plantilla.creadorId == null) return Resultado.Error("Las plantillas de la app no se pueden borrar")
        if (plantilla.creadorId != solicitanteId) return Resultado.Error("Solo quien creó la plantilla puede borrarla")
        if (contar("SELECT COUNT(*) AS n FROM proyectos WHERE plantilla_id = ?", plantillaId) > 0) {
            return Resultado.Error("Algún proyecto usa esta plantilla: no se puede borrar")
        }
        nube.ejecutar(
            Sentencia("DELETE FROM votos WHERE nivel_id IN (SELECT id FROM niveles_peso WHERE plantilla_id = ?)", plantillaId),
            Sentencia("DELETE FROM niveles_peso WHERE plantilla_id = ?", plantillaId),
            Sentencia("DELETE FROM plantillas WHERE id = ?", plantillaId)
        )
        sincronizador.sincronizar()
        Resultado.Exito(Unit)
    }

    /** Abre un ciclo nuevo. Solo el creador, con fechas válidas y sin otro ciclo abierto. */
    suspend fun abrirCiclo(
        proyectoId: String,
        meta: String,
        inicio: LocalDate,
        fin: LocalDate,
        coordinadorId: String,
        solicitanteId: String
    ): Resultado<String> = enLaNube {
        if (creadorDe(proyectoId) != solicitanteId) return Resultado.Error("Solo el creador puede abrir ciclos")
        if (meta.isBlank()) return Resultado.Error("Escribe la meta del ciclo")
        ValidacionFechas.validarCiclo(inicio, fin, hoy())?.let { return Resultado.Error(it) }
        if (!esMiembro(proyectoId, coordinadorId)) return Resultado.Error(COORDINADOR_NO_MIEMBRO)
        if (contar("SELECT COUNT(*) AS n FROM ciclos WHERE proyecto_id = ? AND cerrado = 0", proyectoId) > 0) {
            return Resultado.Error("Ya hay un ciclo abierto: ciérrenlo antes de abrir otro")
        }
        val id = UUID.randomUUID().toString()
        nube.ejecutar(
            "INSERT INTO ciclos (id, proyecto_id, meta, inicio, fin, coordinador_id, cerrado, meta_cumplida) " +
                "VALUES (?, ?, ?, ?, ?, ?, 0, 0)",
            id, proyectoId, meta.trim(), inicio, fin, coordinadorId
        )
        sincronizador.sincronizar()
        Resultado.Exito(id)
    }

    /** Cambia al coordinador del ciclo abierto. Solo puede hacerlo el creador. */
    suspend fun cambiarCoordinador(cicloId: String, coordinadorId: String, solicitanteId: String): Resultado<Unit> = enLaNube {
        val ciclo = nube.consultar<FilaCiclo>(
            "SELECT c.proyecto_id AS proyectoId, p.creador_id AS creadorId, c.cerrado AS cerrado " +
                "FROM ciclos c JOIN proyectos p ON p.id = c.proyecto_id WHERE c.id = ?",
            cicloId
        ).firstOrNull() ?: return Resultado.Error("El ciclo ya no existe")
        if (ciclo.creadorId != solicitanteId) return Resultado.Error("Solo el creador puede cambiar al coordinador")
        if (ciclo.cerrado == 1) return Resultado.Error("El ciclo ya está cerrado")
        if (!esMiembro(ciclo.proyectoId, coordinadorId)) return Resultado.Error(COORDINADOR_NO_MIEMBRO)
        nube.ejecutar("UPDATE ciclos SET coordinador_id = ? WHERE id = ?", coordinadorId, cicloId)
        sincronizador.sincronizar()
        Resultado.Exito(Unit)
    }

    /**
     * Cierra el ciclo; la meta se cumple si tiene tareas y todas están HECHAS.
     * Solo puede hacerlo el coordinador de ese ciclo.
     */
    suspend fun cerrarCiclo(cicloId: String, solicitanteId: String): Resultado<Unit> = enLaNube {
        val ciclo = nube.consultar<FilaCoordinadorCiclo>(
            "SELECT coordinador_id AS coordinadorId, cerrado FROM ciclos WHERE id = ?", cicloId
        ).firstOrNull() ?: return Resultado.Error("El ciclo ya no existe")
        if (ciclo.coordinadorId != solicitanteId) return Resultado.Error("Solo el coordinador del ciclo puede cerrarlo")
        if (ciclo.cerrado == 1) return Resultado.Error("El ciclo ya está cerrado")
        nube.ejecutar(
            "UPDATE ciclos SET cerrado = 1, meta_cumplida = " +
                "(SELECT COUNT(*) > 0 AND SUM(estado <> 'HECHA') = 0 FROM tareas WHERE ciclo_id = ?) " +
                "WHERE id = ? AND cerrado = 0",
            cicloId, cicloId
        )
        sincronizador.sincronizar()
        Resultado.Exito(Unit)
    }

    /** Borra el proyecto con todo su contenido. Solo puede hacerlo su creador. */
    suspend fun borrarProyecto(proyectoId: String, usuarioId: String): Resultado<Unit> = enLaNube {
        val creadorId = creadorDe(proyectoId) ?: return Resultado.Exito(Unit) // ya no existe
        if (creadorId != usuarioId) return Resultado.Error("Solo el creador puede borrar el proyecto")
        val tareas = "SELECT id FROM tareas WHERE ciclo_id IN (SELECT id FROM ciclos WHERE proyecto_id = ?)"
        val entregas = "SELECT id FROM entregas WHERE tarea_id IN ($tareas)"
        nube.ejecutar(
            Sentencia("DELETE FROM archivos WHERE id IN (SELECT archivo_id FROM adjuntos WHERE entrega_id IN ($entregas))", proyectoId),
            Sentencia("DELETE FROM adjuntos WHERE entrega_id IN ($entregas)", proyectoId),
            Sentencia("DELETE FROM entregas WHERE tarea_id IN ($tareas)", proyectoId),
            Sentencia("DELETE FROM votos WHERE tarea_id IN ($tareas)", proyectoId),
            Sentencia("DELETE FROM tareas WHERE ciclo_id IN (SELECT id FROM ciclos WHERE proyecto_id = ?)", proyectoId),
            Sentencia("DELETE FROM ciclos WHERE proyecto_id = ?", proyectoId),
            Sentencia("DELETE FROM miembros WHERE proyecto_id = ?", proyectoId),
            Sentencia("DELETE FROM proyectos WHERE id = ?", proyectoId)
        )
        sincronizador.sincronizar()
        Resultado.Exito(Unit)
    }

    /** El usuario deja el proyecto; sus tareas quedan sin responsable. El creador no puede salir. */
    suspend fun salirDelProyecto(proyectoId: String, usuarioId: String): Resultado<Unit> = enLaNube {
        val creadorId = creadorDe(proyectoId) ?: return Resultado.Exito(Unit)
        if (creadorId == usuarioId) {
            return Resultado.Error("Eres el creador: no puedes salir del proyecto. Si ya no lo necesitan, bórralo.")
        }
        if (coordinaCicloAbierto(proyectoId, usuarioId)) {
            return Resultado.Error("Coordinas el ciclo abierto: pide al creador que cambie al coordinador antes de salir")
        }
        nube.ejecutar(*sentenciasParaQuitar(proyectoId, usuarioId))
        sincronizador.sincronizar()
        Resultado.Exito(Unit)
    }

    /** Saca a un miembro: sus tareas sin terminar quedan sin responsable y vuelven a "pendiente". */
    private fun sentenciasParaQuitar(proyectoId: String, usuarioId: String) = arrayOf(
        Sentencia(
            "UPDATE tareas SET responsable_id = NULL, " +
                "estado = CASE WHEN estado = 'EN_PROGRESO' THEN 'PENDIENTE' ELSE estado END " +
                "WHERE responsable_id = ? AND ciclo_id IN (SELECT id FROM ciclos WHERE proyecto_id = ?)",
            usuarioId, proyectoId
        ),
        Sentencia("DELETE FROM miembros WHERE proyecto_id = ? AND usuario_id = ?", proyectoId, usuarioId)
    )

    private suspend fun creadorDe(proyectoId: String): String? =
        nube.consultar<FilaCreador>("SELECT creador_id AS creadorId FROM proyectos WHERE id = ?", proyectoId)
            .firstOrNull()?.creadorId

    private suspend fun esMiembro(proyectoId: String, usuarioId: String): Boolean =
        contar("SELECT COUNT(*) AS n FROM miembros WHERE proyecto_id = ? AND usuario_id = ?", proyectoId, usuarioId) > 0

    /** Quien coordina el ciclo abierto no puede dejar el proyecto: el ciclo quedaría sin coordinador. */
    private suspend fun coordinaCicloAbierto(proyectoId: String, usuarioId: String): Boolean =
        contar(
            "SELECT COUNT(*) AS n FROM ciclos WHERE proyecto_id = ? AND cerrado = 0 AND coordinador_id = ?",
            proyectoId, usuarioId
        ) > 0

    private suspend fun contar(sql: String, vararg valores: Any?): Int =
        nube.consultar<Conteo>(sql, *valores).firstOrNull()?.n ?: 0
}

@Keep
private data class Conteo(val n: Int)

@Keep
private data class FilaCreador(val creadorId: String)

@Keep
private data class FilaNombre(val nombre: String)

@Keep
private data class FilaCreadorPlantilla(val creadorId: String?)

@Keep
private data class FilaCiclo(val proyectoId: String, val creadorId: String, val cerrado: Int)

@Keep
private data class FilaCoordinadorCiclo(val coordinadorId: String, val cerrado: Int)

private const val COORDINADOR_NO_MIEMBRO = "El coordinador tiene que ser miembro del proyecto"
