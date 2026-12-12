package com.example.gestorequipos.datos.remoto

import com.example.gestorequipos.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Crea una sola vez el cliente de Retrofit para SQLite Cloud (historial de avatares y datos de la app). */
object ClienteSQLiteCloud {

    const val BASE_URL = "https://cchzavwzdz.g1.gateway.sqlite.cloud/"
    const val BASE_DATOS = "listaAvatares.sqlite"
    // Holgado: una entrega puede llevar un archivo de varios megas.
    private const val TIEMPO_ESPERA_SEGUNDOS = 30L

    private val clienteHttp = OkHttpClient.Builder()
        .connectTimeout(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS)
        .readTimeout(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS)
        .writeTimeout(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS)
        // Cada petición lleva la API key, que sale de local.properties al compilar.
        .addInterceptor { cadena ->
            val peticion = cadena.request().newBuilder()
                .header("Authorization", "Bearer ${BuildConfig.SQLITECLOUD_API_KEY}")
                .build()
            cadena.proceed(peticion)
        }
        .build()

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(clienteHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val api: SQLiteCloudApi by lazy { retrofit.create(SQLiteCloudApi::class.java) }

    val nube: BaseDatosNube by lazy { BaseDatosNube(retrofit.create(ApiNube::class.java)) }
}
