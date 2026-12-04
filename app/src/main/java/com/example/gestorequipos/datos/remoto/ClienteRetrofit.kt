package com.example.gestorequipos.datos.remoto

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/** Crea una sola vez el cliente de Retrofit para DiceBear. */
object ClienteRetrofit {

    const val BASE_URL = "https://api.dicebear.com/"
    private const val TIEMPO_ESPERA_SEGUNDOS = 10L

    private val clienteHttp = OkHttpClient.Builder()
        .connectTimeout(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS)
        .readTimeout(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS)
        .build()

    // La API devuelve PNG (ResponseBody), así que no hace falta un convertidor de JSON.
    val api: DiceBearApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(clienteHttp)
            .build()
            .create(DiceBearApi::class.java)
    }
}
