package com.example.gestorequipos.datos.repositorio

import retrofit2.HttpException
import java.io.IOException

/** Resultado de una operación que puede fallar por una regla de negocio. */
sealed interface Resultado<out T> {
    data class Exito<T>(val dato: T) : Resultado<T>
    data class Error(val mensaje: String) : Resultado<Nothing>
}

const val MENSAJE_SIN_CONEXION = "No se pudo conectar con la nube. Revisa tu internet e inténtalo de nuevo."
const val MENSAJE_ERROR_NUBE = "La nube no pudo guardar el cambio. Inténtalo de nuevo."
const val MENSAJE_NUBE_EN_PAUSA = "El servidor de la app está en pausa. Avísale a quien administra la app para que lo reactive."

/** El mensaje para un error HTTP de la nube: [cuerpo] es lo que respondió el servidor (puede faltar). */
fun mensajeDeErrorNube(cuerpo: String?): String =
    if (cuerpo != null && cuerpo.contains("paused", ignoreCase = true)) MENSAJE_NUBE_EN_PAUSA else MENSAJE_ERROR_NUBE

/** Ejecuta un cambio en la nube y convierte los errores de red en un [Resultado.Error] con un mensaje claro. */
inline fun <T> enLaNube(bloque: () -> Resultado<T>): Resultado<T> = try {
    bloque()
} catch (_: IOException) {
    Resultado.Error(MENSAJE_SIN_CONEXION)
} catch (e: HttpException) {
    Resultado.Error(mensajeDeErrorNube(runCatching { e.response()?.errorBody()?.string() }.getOrNull()))
}
