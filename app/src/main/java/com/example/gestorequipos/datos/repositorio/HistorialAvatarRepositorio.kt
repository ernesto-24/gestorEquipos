package com.example.gestorequipos.datos.repositorio

import com.example.gestorequipos.datos.remoto.FilaHistorialRemota
import com.example.gestorequipos.datos.remoto.PeticionSQL
import com.example.gestorequipos.datos.remoto.SQLiteCloudApi
import com.example.gestorequipos.modelo.EstiloAvatar
import retrofit2.HttpException
import java.io.IOException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

/**
 * Historial de avatares guardado en la nube (SQLite Cloud), no en Room.
 * Cada fila guarda el correo del usuario, el estilo y desde cuándo lo usa. La fecha la pone
 * el servidor, así no depende de la hora del celular. La imagen no se guarda: con DiceBear
 * sale siempre igual a partir del correo y el estilo.
 */
class HistorialAvatarRepositorio(
    private val api: SQLiteCloudApi,
    private val zona: ZoneId = ZoneId.systemDefault()
) {

    /** Un estilo del historial con la fecha ya en la hora local. */
    data class Registro(val id: Long, val estilo: EstiloAvatar, val desde: LocalDateTime)

    /** Historial del usuario, del más nuevo al más viejo; null si no hay conexión. */
    suspend fun obtener(correo: String): List<Registro>? = conRed {
        api.consultar(
            "SELECT id, correo, estilo, desde FROM historial_avatares " +
                "WHERE correo = ${textoSql(correo)} ORDER BY desde DESC, id DESC"
        ).data.orEmpty().mapNotNull(::aRegistro)
    }

    /** Anota que el usuario empezó a usar [estilo]. Devuelve false si no hay conexión. */
    suspend fun agregar(correo: String, estilo: EstiloAvatar): Boolean = conRed {
        api.ejecutar(
            PeticionSQL("INSERT INTO historial_avatares (correo, estilo) VALUES (${textoSql(correo)}, ${textoSql(estilo.name)})")
        )
        true
    } ?: false

    private fun aRegistro(fila: FilaHistorialRemota): Registro? {
        // Si en la nube hay un estilo que esta versión de la app no conoce, se salta.
        val estilo = EstiloAvatar.entries.firstOrNull { it.name == fila.estilo } ?: return null
        return Registro(fila.id, estilo, aHoraLocal(fila.desde) ?: return null)
    }

    /** "2026-12-07T15:30:00Z" (o "2026-12-07 15:30:00", siempre UTC) a la hora local del celular. */
    private fun aHoraLocal(texto: String): LocalDateTime? = try {
        val instante = if (texto.endsWith("Z")) {
            Instant.parse(texto)
        } else {
            LocalDateTime.parse(texto.replace(' ', 'T')).toInstant(ZoneOffset.UTC)
        }
        LocalDateTime.ofInstant(instante, zona)
    } catch (_: DateTimeParseException) {
        null
    }

    private suspend fun <T> conRed(bloque: suspend () -> T): T? = try {
        bloque()
    } catch (_: IOException) {
        null // sin internet o se acabó el tiempo de espera
    } catch (_: HttpException) {
        null // el servidor respondió con un error
    }

    companion object {
        /**
         * Texto como literal de SQL: entre comillas simples y con las comillas internas duplicadas,
         * así un correo con ' no puede cambiar la consulta (inyección SQL).
         */
        fun textoSql(texto: String): String = "'" + texto.replace("'", "''") + "'"
    }
}
