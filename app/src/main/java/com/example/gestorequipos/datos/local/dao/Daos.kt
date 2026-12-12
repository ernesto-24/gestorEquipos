package com.example.gestorequipos.datos.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.gestorequipos.datos.local.entidades.AdjuntoEntity
import com.example.gestorequipos.datos.local.entidades.AvatarEntity
import com.example.gestorequipos.datos.local.entidades.CicloEntity
import com.example.gestorequipos.datos.local.entidades.EntregaEntity
import com.example.gestorequipos.datos.local.entidades.MiembroEntity
import com.example.gestorequipos.datos.local.entidades.NivelPesoEntity
import com.example.gestorequipos.datos.local.entidades.PlantillaConNiveles
import com.example.gestorequipos.datos.local.entidades.PlantillaEntity
import com.example.gestorequipos.datos.local.entidades.ProyectoCompleto
import com.example.gestorequipos.datos.local.entidades.ProyectoEntity
import com.example.gestorequipos.datos.local.entidades.TareaCompleta
import com.example.gestorequipos.datos.local.entidades.TareaEntity
import com.example.gestorequipos.datos.local.entidades.UsuarioEntity
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.TipoPlan
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {
    /** Crea o actualiza el usuario (sin borrarlo, así no se pierden sus proyectos ni su avatar). */
    @Upsert
    suspend fun guardar(usuario: UsuarioEntity)

    @Upsert
    suspend fun guardarTodos(usuarios: List<UsuarioEntity>)

    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun buscarPorCorreo(correo: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun buscarPorId(id: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id")
    fun observarPorId(id: String): Flow<UsuarioEntity?>

    /** Crea el usuario solo si todavía no está en Room (por ejemplo, la primera vez sin internet). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarSiNoExiste(usuario: UsuarioEntity)

    @Query("UPDATE usuarios SET nombre = :nombre WHERE id = :id")
    suspend fun actualizarNombre(id: String, nombre: String)

    @Query("UPDATE usuarios SET plan = :plan WHERE id = :id")
    suspend fun actualizarPlan(id: String, plan: TipoPlan)

    @Query("UPDATE usuarios SET estiloAvatar = :estilo WHERE id = :id")
    suspend fun actualizarEstiloAvatar(id: String, estilo: EstiloAvatar)
}

@Dao
interface PlantillaDao {
    @Transaction
    @Query("SELECT * FROM plantillas_peso ORDER BY nombre")
    fun observarTodas(): Flow<List<PlantillaConNiveles>>
}

@Dao
interface ProyectoDao {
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
}

@Dao
interface TareaDao {
    @Transaction
    @Query("SELECT * FROM tareas WHERE id = :id")
    fun observarPorId(id: String): Flow<TareaCompleta?>
}

/**
 * Copia en Room lo que hay en la nube. Room es solo una caché: las pantallas la leen,
 * y cada cambio se escribe primero en la nube y después se vuelve a copiar.
 */
@Dao
interface SincronizacionDao {
    @Query("DELETE FROM adjuntos") suspend fun borrarAdjuntos()
    @Query("DELETE FROM entregas") suspend fun borrarEntregas()
    @Query("DELETE FROM tareas") suspend fun borrarTareas()
    @Query("DELETE FROM ciclos") suspend fun borrarCiclos()
    @Query("DELETE FROM miembros_proyecto") suspend fun borrarMiembros()
    @Query("DELETE FROM proyectos") suspend fun borrarProyectos()
    @Query("DELETE FROM niveles_peso") suspend fun borrarNiveles()
    @Query("DELETE FROM plantillas_peso") suspend fun borrarPlantillas()

    @Upsert suspend fun guardarUsuarios(usuarios: List<UsuarioEntity>)
    @Insert suspend fun insertarPlantillas(plantillas: List<PlantillaEntity>)
    @Insert suspend fun insertarNiveles(niveles: List<NivelPesoEntity>)
    @Insert suspend fun insertarProyectos(proyectos: List<ProyectoEntity>)
    @Insert suspend fun insertarMiembros(miembros: List<MiembroEntity>)
    @Insert suspend fun insertarCiclos(ciclos: List<CicloEntity>)
    @Insert suspend fun insertarTareas(tareas: List<TareaEntity>)
    @Insert suspend fun insertarEntregas(entregas: List<EntregaEntity>)
    @Insert suspend fun insertarAdjuntos(adjuntos: List<AdjuntoEntity>)

    /** Cambia todo el contenido por [copia] en una sola transacción (las pantallas no ven el paso intermedio). */
    @Transaction
    suspend fun reemplazar(copia: CopiaLocal) {
        // De hijos a padres, para no romper las claves foráneas.
        borrarAdjuntos()
        borrarEntregas()
        borrarTareas()
        borrarCiclos()
        borrarMiembros()
        borrarProyectos()
        borrarNiveles()
        borrarPlantillas()

        guardarUsuarios(copia.usuarios)
        insertarPlantillas(copia.plantillas)
        insertarNiveles(copia.niveles)
        insertarProyectos(copia.proyectos)
        insertarMiembros(copia.miembros)
        insertarCiclos(copia.ciclos)
        insertarTareas(copia.tareas)
        insertarEntregas(copia.entregas)
        insertarAdjuntos(copia.adjuntos)
    }
}

/** Todo lo que se copia de la nube a Room en una sincronización. */
data class CopiaLocal(
    val usuarios: List<UsuarioEntity>,
    val plantillas: List<PlantillaEntity>,
    val niveles: List<NivelPesoEntity>,
    val proyectos: List<ProyectoEntity>,
    val miembros: List<MiembroEntity>,
    val ciclos: List<CicloEntity>,
    val tareas: List<TareaEntity>,
    val entregas: List<EntregaEntity>,
    val adjuntos: List<AdjuntoEntity>
)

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
