package com.example.gestorequipos.datos.remoto

import androidx.annotation.Keep
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.reflect.TypeToken
import retrofit2.HttpException
import retrofit2.http.Body
import retrofit2.http.POST
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime

/** API REST de SQLite Cloud (Weblite) para cualquier sentencia SQL. */
interface ApiNube {
    @POST("v2/weblite/sql")
    suspend fun ejecutar(@Body peticion: PeticionSQL): RespuestaNube
}

/** Respuesta cruda: en un SELECT, `data` es una lista de objetos (una fila por objeto). */
@Keep
data class RespuestaNube(val data: JsonElement?)

/**
 * Una sentencia SQL con sus valores. Cada `?` se cambia por el valor escrito como literal de SQL
 * (los textos entre comillas y con las comillas internas duplicadas), así ningún dato que escriba
 * el usuario puede cambiar la consulta (inyección SQL).
 */
class Sentencia(private val sql: String, private vararg val valores: Any?) {

    fun aSql(): String {
        val resultado = StringBuilder()
        var siguiente = 0
        for (caracter in sql) {
            if (caracter == '?') {
                require(siguiente < valores.size) { "Faltan valores para: $sql" }
                resultado.append(literal(valores[siguiente++]))
            } else {
                resultado.append(caracter)
            }
        }
        require(siguiente == valores.size) { "Sobran valores para: $sql" }
        return resultado.toString()
    }

    override fun toString() = aSql()

    companion object {
        /** Un valor de Kotlin como literal de SQL. */
        fun literal(valor: Any?): String = when (valor) {
            null -> "NULL"
            is Boolean -> if (valor) "1" else "0"
            is Int, is Long -> valor.toString()
            is Enum<*> -> texto(valor.name)
            is String -> texto(valor)
            is LocalDate, is LocalDateTime -> texto(valor.toString())
            else -> throw IllegalArgumentException("Tipo no soportado en SQL: ${valor::class.simpleName}")
        }

        private fun texto(texto: String) = "'" + texto.replace("'", "''") + "'"
    }
}

/**
 * La base de datos de la nube (SQLite Cloud), con la que se comparten los datos entre teléfonos.
 * Si no hay internet o el servidor responde con error, lanza `IOException` o `HttpException`:
 * los repositorios las convierten en un mensaje para el usuario.
 */
class BaseDatosNube(private val api: ApiNube, private val gson: Gson = Gson()) {

    /** Ejecuta un SELECT y convierte cada fila en un [clase] (los nombres de columna son los campos). */
    suspend fun <T> consultar(clase: Class<T>, sentencia: Sentencia): List<T> {
        val datos = api.ejecutar(PeticionSQL(sentencia.aSql())).data
        if (datos == null || !datos.isJsonArray) return emptyList()
        val tipo = TypeToken.getParameterized(List::class.java, clase).type
        return gson.fromJson(datos, tipo)
    }

    suspend inline fun <reified T> consultar(sql: String, vararg valores: Any?): List<T> =
        consultar(T::class.java, Sentencia(sql, *valores))

    /**
     * Ejecuta las sentencias que escriben. Si son varias van juntas en una transacción:
     * si una falla, no se guarda ninguna.
     */
    suspend fun ejecutar(vararg sentencias: Sentencia) {
        if (sentencias.isEmpty()) return
        val sql = if (sentencias.size == 1) {
            sentencias.single().aSql()
        } else {
            sentencias.joinToString(separator = "; ", prefix = "BEGIN; ", postfix = "; COMMIT;") { it.aSql() }
        }
        api.ejecutar(PeticionSQL(sql))
    }

    suspend fun ejecutar(sql: String, vararg valores: Any?) = ejecutar(Sentencia(sql, *valores))
}

/** Ejecuta [bloque]; si falla por falta de internet o por un error del servidor, devuelve null. */
suspend fun <T> nullSiFallaLaRed(bloque: suspend () -> T): T? = try {
    bloque()
} catch (_: IOException) {
    null
} catch (_: HttpException) {
    null
}
