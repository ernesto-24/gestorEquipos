package com.example.gestorequipos.datos.remoto

import androidx.annotation.Keep
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * API REST de SQLite Cloud (Weblite): ejecuta SQL en la base de la nube.
 * La API key se manda en el encabezado Authorization (lo agrega [ClienteSQLiteCloud]).
 */
interface SQLiteCloudApi {
    /** Consultas de lectura (SELECT). */
    @GET("v2/weblite/sql")
    suspend fun consultar(
        @Query("sql") sql: String,
        @Query("database") baseDatos: String = ClienteSQLiteCloud.BASE_DATOS
    ): RespuestaSQLiteCloud<List<FilaHistorialRemota>>

    /** Sentencias que escriben (INSERT); la respuesta no se usa. */
    @POST("v2/weblite/sql")
    suspend fun ejecutar(@Body peticion: PeticionSQL): RespuestaSQLiteCloud<Any>
}

@Keep
data class PeticionSQL(
    val sql: String,
    val database: String = ClienteSQLiteCloud.BASE_DATOS
)

@Keep
data class RespuestaSQLiteCloud<T>(val data: T?)

/** Una fila de la tabla historial_avatares de la nube. */
@Keep
data class FilaHistorialRemota(
    val id: Long,
    val correo: String,
    /** Nombre del enum EstiloAvatar, por ejemplo "BOTTTS". */
    val estilo: String,
    /** Hora del servidor en UTC, por ejemplo "2026-12-07T15:30:00Z". */
    val desde: String
)
