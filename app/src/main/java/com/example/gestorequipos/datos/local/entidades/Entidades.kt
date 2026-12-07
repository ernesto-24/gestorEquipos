package com.example.gestorequipos.datos.local.entidades

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.TipoAdjunto
import com.example.gestorequipos.modelo.TipoPlan
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["correo"], unique = true)]
)
data class UsuarioEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val correo: String,
    val contrasenaHash: String,
    val sal: String,
    val plan: TipoPlan,
    val estiloAvatar: EstiloAvatar
)

@Entity(tableName = "plantillas_peso")
data class PlantillaEntity(
    @PrimaryKey val id: String,
    val nombre: String
)

@Entity(
    tableName = "niveles_peso",
    foreignKeys = [
        ForeignKey(
            entity = PlantillaEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantillaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantillaId")]
)
data class NivelPesoEntity(
    @PrimaryKey val id: String,
    val plantillaId: String,
    val etiqueta: String,
    val valor: Int,
    val orden: Int
)

@Entity(
    tableName = "proyectos",
    foreignKeys = [
        ForeignKey(entity = UsuarioEntity::class, parentColumns = ["id"], childColumns = ["creadorId"]),
        ForeignKey(
            entity = PlantillaEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantillaId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("creadorId"), Index("plantillaId")]
)
data class ProyectoEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val creadorId: String,
    val plantillaId: String?,
    val recompensasActivas: Boolean
)

@Entity(
    tableName = "miembros_proyecto",
    primaryKeys = ["proyectoId", "usuarioId"],
    foreignKeys = [
        ForeignKey(
            entity = ProyectoEntity::class,
            parentColumns = ["id"],
            childColumns = ["proyectoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["usuarioId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("usuarioId")]
)
data class MiembroEntity(
    val proyectoId: String,
    val usuarioId: String
)

@Entity(
    tableName = "ciclos",
    foreignKeys = [
        ForeignKey(
            entity = ProyectoEntity::class,
            parentColumns = ["id"],
            childColumns = ["proyectoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(entity = UsuarioEntity::class, parentColumns = ["id"], childColumns = ["coordinadorId"])
    ],
    indices = [Index("proyectoId"), Index("coordinadorId")]
)
data class CicloEntity(
    @PrimaryKey val id: String,
    val proyectoId: String,
    val meta: String,
    val inicio: LocalDate,
    val fin: LocalDate,
    val coordinadorId: String,
    val cerrado: Boolean,
    val metaCumplida: Boolean
)

@Entity(
    tableName = "tareas",
    foreignKeys = [
        ForeignKey(
            entity = CicloEntity::class,
            parentColumns = ["id"],
            childColumns = ["cicloId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["responsableId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = NivelPesoEntity::class,
            parentColumns = ["id"],
            childColumns = ["pesoId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("cicloId"), Index("responsableId"), Index("pesoId")]
)
data class TareaEntity(
    @PrimaryKey val id: String,
    val cicloId: String,
    val titulo: String,
    val fechaLimite: LocalDate,
    val responsableId: String?,
    val pesoId: String?,
    val cantidadVotos: Int,
    val estado: EstadoTarea,
    val fueATiempo: Boolean
)

@Entity(
    tableName = "entregas",
    foreignKeys = [
        ForeignKey(
            entity = TareaEntity::class,
            parentColumns = ["id"],
            childColumns = ["tareaId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(entity = UsuarioEntity::class, parentColumns = ["id"], childColumns = ["autorId"]),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["revisorId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("tareaId"), Index("autorId"), Index("revisorId")]
)
data class EntregaEntity(
    @PrimaryKey val id: String,
    val tareaId: String,
    val autorId: String,
    val mensaje: String,
    val fecha: LocalDateTime,
    val revisorId: String?,
    val aprobada: Boolean?
)

@Entity(
    tableName = "adjuntos",
    foreignKeys = [
        ForeignKey(
            entity = EntregaEntity::class,
            parentColumns = ["id"],
            childColumns = ["entregaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("entregaId")]
)
data class AdjuntoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entregaId: String,
    val tipo: TipoAdjunto,
    val contenido: String
)

/**
 * Caché del avatar PNG descargado de DiceBear (uno por usuario).
 * Se vuelve a descargar solo si el usuario cambia de [estilo].
 */
@Entity(
    tableName = "avatares",
    foreignKeys = [
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["usuarioId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AvatarEntity(
    @PrimaryKey val usuarioId: String,
    /** Valor del estilo en la API, por ejemplo "bottts". */
    val estilo: String,
    /** Semilla usada en la descarga: el correo del usuario. */
    val semilla: String,
    val imagen: ByteArray,
    /** Momento de la descarga, en milisegundos. */
    val descargadoEn: Long
) {
    // Un ByteArray se compara por referencia; aquí se compara su contenido.
    override fun equals(other: Any?): Boolean =
        other is AvatarEntity &&
            usuarioId == other.usuarioId &&
            estilo == other.estilo &&
            semilla == other.semilla &&
            imagen.contentEquals(other.imagen) &&
            descargadoEn == other.descargadoEn

    override fun hashCode(): Int =
        listOf(usuarioId, estilo, semilla, imagen.contentHashCode(), descargadoEn).hashCode()
}

/** Cada estilo de avatar que tuvo un usuario, para mostrar su historial en el perfil. */
@Entity(
    tableName = "historial_avatares",
    foreignKeys = [
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["usuarioId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("usuarioId")]
)
data class HistorialAvatarEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: String,
    val estilo: EstiloAvatar,
    /** PNG del avatar; null si todavía no se pudo descargar (sin internet). */
    val imagen: ByteArray?,
    /** Desde cuándo usa este estilo, en milisegundos. */
    val desde: Long
) {
    override fun equals(other: Any?): Boolean =
        other is HistorialAvatarEntity &&
            id == other.id &&
            usuarioId == other.usuarioId &&
            estilo == other.estilo &&
            imagen.contentEquals(other.imagen) &&
            desde == other.desde

    override fun hashCode(): Int = listOf(id, usuarioId, estilo, imagen.contentHashCode(), desde).hashCode()
}
