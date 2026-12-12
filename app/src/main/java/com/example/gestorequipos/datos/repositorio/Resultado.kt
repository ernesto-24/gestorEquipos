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

/** Ejecuta un cambio en la nube y convierte los errores de red en un [Resultado.Error] con un mensaje claro. */
inline fun <T> enLaNube(bloque: () -> Resultado<T>): Resultado<T> = try {
    bloque()
} catch (_: IOException) {
    Resultado.Error(MENSAJE_SIN_CONEXION)
} catch (_: HttpException) {
    Resultado.Error(MENSAJE_ERROR_NUBE)
}
