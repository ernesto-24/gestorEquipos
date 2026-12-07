package com.example.gestorequipos.datos.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.gestorequipos.datos.local.entidades.AdjuntoEntity
import com.example.gestorequipos.datos.local.entidades.AvatarEntity
import com.example.gestorequipos.datos.local.entidades.CicloEntity
import com.example.gestorequipos.datos.local.entidades.EntregaEntity
import com.example.gestorequipos.datos.local.entidades.HistorialAvatarEntity
import com.example.gestorequipos.datos.local.entidades.MiembroEntity
import com.example.gestorequipos.datos.local.entidades.NivelPesoEntity
import com.example.gestorequipos.datos.local.entidades.PlantillaConNiveles
import com.example.gestorequipos.datos.local.entidades.PlantillaEntity
import com.example.gestorequipos.datos.local.entidades.ProyectoCompleto
import com.example.gestorequipos.datos.local.entidades.ProyectoEntity
import com.example.gestorequipos.datos.local.entidades.TareaCompleta
import com.example.gestorequipos.datos.local.entidades.TareaEntity
import com.example.gestorequipos.datos.local.entidades.UsuarioEntity
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.TipoPlan
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(usuario: UsuarioEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(usuarios: List<UsuarioEntity>)

    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun buscarPorCorreo(correo: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun buscarPorId(id: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id")
    fun observarPorId(id: String): Flow<UsuarioEntity?>

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contar(): Int

    @Query("UPDATE usuarios SET plan = :plan WHERE id = :id")
    suspend fun actualizarPlan(id: String, plan: TipoPlan)

    @Query("UPDATE usuarios SET estiloAvatar = :estilo WHERE id = :id")
    suspend fun actualizarEstiloAvatar(id: String, estilo: EstiloAvatar)
}

@Dao
interface PlantillaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPlantillas(plantillas: List<PlantillaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarNiveles(niveles: List<NivelPesoEntity>)

    @Transaction
    @Query("SELECT * FROM plantillas_peso ORDER BY nombre")
    fun observarTodas(): Flow<List<PlantillaConNiveles>>
}

@Dao
interface ProyectoDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(proyecto: ProyectoEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarMiembros(miembros: List<MiembroEntity>)

    /** Proyectos donde el usuario es miembro, con todo su contenido. */
    @Transaction
    @Query(
        """
        SELECT p.* FROM proyectos p
        INNER JOIN miembros_proyecto m ON m.proyectoId = p.id
        WHERE m.usuarioId = :usuarioId
        ORDER BY p.nombre
        """
    )
    fun observarDeUsuario(usuarioId: String): Flow<List<ProyectoCompleto>>

    @Transaction
    @Query("SELECT * FROM proyectos WHERE id = :id")
    fun observarPorId(id: String): Flow<ProyectoCompleto?>

    @Query("SELECT COUNT(*) FROM proyectos WHERE creadorId = :usuarioId")
    suspend fun contarCreadosPor(usuarioId: String): Int

    @Query("UPDATE proyectos SET plantillaId = :plantillaId, recompensasActivas = :recompensas WHERE id = :id")
    suspend fun actualizarConfiguracion(id: String, plantillaId: String?, recompensas: Boolean)
}

@Dao
interface CicloDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(ciclo: CicloEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(ciclos: List<CicloEntity>)

    @Query("UPDATE ciclos SET cerrado = 1, metaCumplida = :metaCumplida WHERE id = :id")
    suspend fun cerrar(id: String, metaCumplida: Boolean)
}

@Dao
interface TareaDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(tarea: TareaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodas(tareas: List<TareaEntity>)

    @Transaction
    @Query("SELECT * FROM tareas WHERE id = :id")
    fun observarPorId(id: String): Flow<TareaCompleta?>

    @Query("SELECT * FROM tareas WHERE id = :id")
    suspend fun buscarPorId(id: String): TareaEntity?

    @Query("SELECT * FROM tareas WHERE cicloId = :cicloId")
    suspend fun deCiclo(cicloId: String): List<TareaEntity>

    @Query("UPDATE tareas SET responsableId = :usuarioId WHERE id = :id")
    suspend fun asignar(id: String, usuarioId: String?)

    @Query("UPDATE tareas SET estado = :estado WHERE id = :id")
    suspend fun actualizarEstado(id: String, estado: EstadoTarea)

    @Query("UPDATE tareas SET pesoId = :nivelId, cantidadVotos = cantidadVotos + 1 WHERE id = :id")
    suspend fun registrarVoto(id: String, nivelId: String)

    @Query("UPDATE tareas SET fueATiempo = :aTiempo WHERE id = :id")
    suspend fun marcarATiempo(id: String, aTiempo: Boolean)
}

@Dao
interface EntregaDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(entrega: EntregaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodas(entregas: List<EntregaEntity>)

    @Insert
    suspend fun insertarAdjuntos(adjuntos: List<AdjuntoEntity>)

    /** Guarda la entrega y sus adjuntos juntos (o ninguno si algo falla). */
    @Transaction
    suspend fun insertarConAdjuntos(entrega: EntregaEntity, adjuntos: List<AdjuntoEntity>) {
        insertar(entrega)
        insertarAdjuntos(adjuntos)
    }

    @Query("SELECT * FROM entregas WHERE id = :id")
    suspend fun buscarPorId(id: String): EntregaEntity?

    @Query("UPDATE entregas SET revisorId = :revisorId, aprobada = :aprobada WHERE id = :id")
    suspend fun revisar(id: String, revisorId: String, aprobada: Boolean)
}

@Dao
interface AvatarDao {
    @Query("SELECT * FROM avatares WHERE usuarioId = :usuarioId")
    fun observar(usuarioId: String): Flow<AvatarEntity?>

    @Query("SELECT * FROM avatares WHERE usuarioId = :usuarioId")
    suspend fun buscar(usuarioId: String): AvatarEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(avatar: AvatarEntity)

    /** Borra los avatares descargados antes de [antesDe] (milisegundos). */
    @Query("DELETE FROM avatares WHERE descargadoEn < :antesDe")
    suspend fun borrarViejos(antesDe: Long)
}

@Dao
interface HistorialAvatarDao {
    /** Historial del usuario, del avatar más nuevo al más viejo. */
    @Query("SELECT * FROM historial_avatares WHERE usuarioId = :usuarioId ORDER BY desde DESC, id DESC")
    fun observarDeUsuario(usuarioId: String): Flow<List<HistorialAvatarEntity>>

    @Query("SELECT * FROM historial_avatares WHERE usuarioId = :usuarioId ORDER BY desde DESC, id DESC LIMIT 1")
    suspend fun ultimo(usuarioId: String): HistorialAvatarEntity?

    @Insert
    suspend fun insertar(entrada: HistorialAvatarEntity)

    @Query("UPDATE historial_avatares SET imagen = :imagen WHERE id = :id")
    suspend fun ponerImagen(id: Long, imagen: ByteArray)
}
