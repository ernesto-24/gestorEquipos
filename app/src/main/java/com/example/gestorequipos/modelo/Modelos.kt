package com.example.gestorequipos.modelo

import java.time.LocalDate
import java.time.LocalDateTime

enum class TipoPlan(val maxProyectos: Int?, val conAnuncios: Boolean) {
    GRATIS(maxProyectos = 3, conAnuncios = true),
    PREMIUM(maxProyectos = null, conAnuncios = false)
}

/** Estilos de avatar de DiceBear; [valorApi] es el nombre que va en la URL. */
enum class EstiloAvatar(val valorApi: String, val nombreVisible: String) {
    ADVENTURER("adventurer", "Aventurero"),
    BOTTTS("bottts", "Robot"),
    FUN_EMOJI("fun-emoji", "Emoji"),
    LORELEI("lorelei", "Ilustración"),
    INITIALS("initials", "Iniciales")
}

data class Usuario(
    val id: String,
    val nombre: String,
    val correo: String,
    val plan: TipoPlan,
    val estiloAvatar: EstiloAvatar = EstiloAvatar.ADVENTURER
)

/** Un avatar que tuvo el usuario: el estilo, su imagen (si se pudo descargar) y desde cuándo lo usa. */
data class EntradaHistorialAvatar(
    val id: Long,
    val estilo: EstiloAvatar,
    val imagen: ByteArray?,
    val desde: LocalDateTime
) {
    // Un ByteArray se compara por referencia; aquí se compara su contenido.
    override fun equals(other: Any?): Boolean =
        other is EntradaHistorialAvatar &&
            id == other.id &&
            estilo == other.estilo &&
            imagen.contentEquals(other.imagen) &&
            desde == other.desde

    override fun hashCode(): Int = listOf(id, estilo, imagen.contentHashCode(), desde).hashCode()
}

data class NivelPeso(
    val id: String,
    val etiqueta: String,
    val valor: Int
)

/** Plantilla global de niveles. [creadorId] es null en las plantillas de la app. */
data class PlantillaPesos(
    val id: String,
    val nombre: String,
    val niveles: List<NivelPeso>,
    val creadorId: String? = null,
    val creadorNombre: String? = null
) {
    val esDeLaApp: Boolean get() = creadorId == null
}

/** Un nivel de una plantilla que todavía no se guardó. */
data class NivelNuevo(val etiqueta: String, val valor: Int)

/** ARCHIVO: contenido = nombre del archivo; ENLACE: contenido = URL; NOTA: contenido = texto. */
enum class TipoAdjunto { ARCHIVO, ENLACE, NOTA }

/** Un adjunto ya guardado. [archivoId] apunta a la tabla `archivos` de la nube (solo para ARCHIVO). */
data class Adjunto(
    val tipo: TipoAdjunto,
    val contenido: String,
    val archivoId: String? = null
)

/** Adjuntos del borrador de una entrega: todavía no se subieron a la nube. */
sealed interface AdjuntoNuevo {
    data class Nota(val texto: String) : AdjuntoNuevo
    data class Enlace(val url: String) : AdjuntoNuevo

    /** No es data class a propósito: comparar ByteArray por contenido no tiene sentido aquí. */
    class Archivo(val nombre: String, val tipoMime: String, val bytes: ByteArray) : AdjuntoNuevo {
        val tamano: Int get() = bytes.size
    }
}

/** Un archivo bajado de la nube, listo para guardarlo en la caché y abrirlo. */
class ArchivoDescargado(val nombre: String, val tipoMime: String, val bytes: ByteArray)

data class Entrega(
    val id: String,
    val autor: Usuario,
    val mensaje: String,
    val fecha: LocalDateTime,
    val adjuntos: List<Adjunto>,
    val revisor: Usuario?,
    val aprobada: Boolean?
)

enum class EstadoTarea { PENDIENTE, EN_PROGRESO, EN_REVISION, HECHA }

data class Tarea(
    val id: String,
    val titulo: String,
    val fechaLimite: LocalDate,
    val responsable: Usuario?,
    val peso: NivelPeso?,
    val cantidadVotos: Int,
    val entregas: List<Entrega>,
    val estado: EstadoTarea,
    val fueATiempo: Boolean
)

data class Ciclo(
    val id: String,
    val meta: String,
    val inicio: LocalDate,
    val fin: LocalDate,
    val coordinador: Usuario,
    val tareas: List<Tarea>,
    val cerrado: Boolean,
    val metaCumplida: Boolean
)

data class Proyecto(
    val id: String,
    val nombre: String,
    val creador: Usuario,
    val miembros: List<Usuario>,
    val plantilla: PlantillaPesos?,
    val recompensasActivas: Boolean,
    val ciclos: List<Ciclo>
)

data class InformeContribucion(
    val usuario: Usuario,
    val tareasHechas: Int,
    val porcentajeATiempo: Double,
    val puntos: Int?,
    val racha: Int?
)
