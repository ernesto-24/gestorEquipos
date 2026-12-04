package com.example.gestorequipos.datos.remoto

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** API pública de DiceBear: devuelve un PNG generado a partir de una semilla. No pide clave. */
interface DiceBearApi {
    @GET("9.x/{estilo}/png")
    suspend fun avatar(
        @Path("estilo") estilo: String,
        @Query("seed") semilla: String,
        @Query("size") tamano: Int = 128
    ): ResponseBody
}
