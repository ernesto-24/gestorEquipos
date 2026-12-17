package com.example.gestorequipos.datos.remoto

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Crea una sola vez el cliente de Retrofit para la API de consejos. */
object ClienteRetrofitConsejo {

    // La base URL SIEMPRE termina en "/".
    private const val BASE_URL = "https://api.adviceslip.com/"

    // by lazy: se crea la primera vez que alguien lo usa, y después se reutiliza.
    val api: ConsejoApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            // Gson convierte el JSON de la respuesta en nuestros DTO.
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ConsejoApi::class.java)
    }
}
