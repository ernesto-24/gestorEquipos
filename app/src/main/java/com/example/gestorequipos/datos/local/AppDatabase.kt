package com.example.gestorequipos.datos.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.gestorequipos.datos.local.dao.AvatarDao
import com.example.gestorequipos.datos.local.dao.NotaDao
import com.example.gestorequipos.datos.local.dao.PlantillaDao
import com.example.gestorequipos.datos.local.dao.ProyectoDao
import com.example.gestorequipos.datos.local.dao.SincronizacionDao
import com.example.gestorequipos.datos.local.dao.TareaDao
import com.example.gestorequipos.datos.local.dao.UsuarioDao
import com.example.gestorequipos.datos.local.entidades.AdjuntoEntity
import com.example.gestorequipos.datos.local.entidades.AvatarEntity
import com.example.gestorequipos.datos.local.entidades.CicloEntity
import com.example.gestorequipos.datos.local.entidades.EntregaEntity
import com.example.gestorequipos.datos.local.entidades.MiembroEntity
import com.example.gestorequipos.datos.local.entidades.NivelPesoEntity
import com.example.gestorequipos.datos.local.entidades.NotaEntity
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
        // Molde de práctica de Room: tabla solo local, no va a la nube.
        NotaEntity::class
    ],
    version = 11,
    exportSchema = false
)
@TypeConverters(Convertidores::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao
    abstract fun plantillaDao(): PlantillaDao
    abstract fun proyectoDao(): ProyectoDao
    abstract fun tareaDao(): TareaDao
    abstract fun avatarDao(): AvatarDao
    abstract fun sincronizacionDao(): SincronizacionDao
    abstract fun notaDao(): NotaDao

    companion object {
        private const val NOMBRE = "gestor_equipos.db"

        @Volatile
        private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NOMBRE)
                    // Versión 2 agrega la tabla "avatares"; la 3 tuvo "historial_avatares", que en la 4
                    // pasó a la nube (SQLite Cloud). La 5 quita las contraseñas de "usuarios" (ahora las
                    // maneja Firebase Authentication). La 6 usa el uid de Firebase como id del usuario
                    // y deja de cargar los datos de ejemplo. Desde la 7 Room es solo una copia de la nube
                    // (SQLite Cloud). No escribimos una migración: si la BD es de una versión anterior,
                    // Room la borra y la crea de nuevo, y se vuelve a llenar desde la nube.
                    // La 11 agrega "notas" (molde de práctica, solo en el celular).
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instancia = it }
            }
    }
}
