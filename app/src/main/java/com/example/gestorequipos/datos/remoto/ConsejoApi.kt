package com.example.gestorequipos.datos.remoto

import retrofit2.http.GET

/**
 * Interface de Retrofit: aquí solo se DESCRIBEN las llamadas, Retrofit escribe el código.
 * La ruta de @GET se pega al final de la base URL: https://api.adviceslip.com/ + "advice".
 */
interface ConsejoApi {

    // suspend: se llama desde una corrutina y no congela la pantalla mientras espera.
    @GET("advice")
    suspend fun obtenerConsejo(): RespuestaConsejoDto
}
