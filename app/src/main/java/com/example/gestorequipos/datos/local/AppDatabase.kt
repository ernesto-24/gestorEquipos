package com.example.gestorequipos.datos.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.gestorequipos.datos.local.dao.AvatarDao
import com.example.gestorequipos.datos.local.dao.CicloDao
import com.example.gestorequipos.datos.local.dao.EntregaDao
import com.example.gestorequipos.datos.local.dao.HistorialAvatarDao
import com.example.gestorequipos.datos.local.dao.PlantillaDao
import com.example.gestorequipos.datos.local.dao.ProyectoDao
import com.example.gestorequipos.datos.local.dao.TareaDao
import com.example.gestorequipos.datos.local.dao.UsuarioDao
import com.example.gestorequipos.datos.local.entidades.AdjuntoEntity
import com.example.gestorequipos.datos.local.entidades.AvatarEntity
import com.example.gestorequipos.datos.local.entidades.CicloEntity
import com.example.gestorequipos.datos.local.entidades.EntregaEntity
import com.example.gestorequipos.datos.local.entidades.HistorialAvatarEntity
import com.example.gestorequipos.datos.local.entidades.MiembroEntity
import com.example.gestorequipos.datos.local.entidades.NivelPesoEntity
import com.example.gestorequipos.datos.local.entidades.PlantillaEntity
import com.example.gestorequipos.datos.local.entidades.ProyectoEntity
import com.example.gestorequipos.datos.local.entidades.TareaEntity
import com.example.gestorequipos.datos.local.entidades.UsuarioEntity
import java.time.LocalDate
import java.time.LocalDateTime

/** Convierte las fechas a texto ISO para guardarlas en SQLite. Los enums los guarda Room solo. */
class Convertidores {
    @TypeConverter fun localDateATexto(fecha: LocalDate?): String? = fecha?.toString()
    @TypeConverter fun textoALocalDate(texto: String?): LocalDate? = texto?.let(LocalDate::parse)
    @TypeConverter fun localDateTimeATexto(fecha: LocalDateTime?): String? = fecha?.toString()
    @TypeConverter fun textoALocalDateTime(texto: String?): LocalDateTime? = texto?.let(LocalDateTime::parse)
}

@Database(
    entities = [
        UsuarioEntity::class,
        PlantillaEntity::class,
        NivelPesoEntity::class,
        ProyectoEntity::class,
        MiembroEntity::class,
        CicloEntity::class,
        TareaEntity::class,
        EntregaEntity::class,
        AdjuntoEntity::class,
        AvatarEntity::class,
        HistorialAvatarEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Convertidores::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao
    abstract fun plantillaDao(): PlantillaDao
    abstract fun proyectoDao(): ProyectoDao
    abstract fun cicloDao(): CicloDao
    abstract fun tareaDao(): TareaDao
    abstract fun entregaDao(): EntregaDao
    abstract fun avatarDao(): AvatarDao
    abstract fun historialAvatarDao(): HistorialAvatarDao

    companion object {
        private const val NOMBRE = "gestor_equipos.db"

        @Volatile
        private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NOMBRE)
                    // Versión 2 agrega la tabla "avatares" y la 3, "historial_avatares". No escribimos una migración: si la BD es de
                    // una versión anterior, Room la borra y la crea de nuevo. No se pierde nada importante
                    // porque al quedar vacía CargadorDatosIniciales vuelve a copiar DatosEjemplo solo.
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instancia = it }
            }
    }
}
