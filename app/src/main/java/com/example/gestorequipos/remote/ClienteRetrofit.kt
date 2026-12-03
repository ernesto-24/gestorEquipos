package com.example.gestorequipos.remote

import com.example.gestorequipos.remote.timeapi.TimeApiService
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ClienteRetrofit {

    private const val URL_TIME_API = "https://timeapi.io/"

    val timeApi: TimeApiService by lazy {
        Retrofit.Builder()
            .baseUrl(URL_TIME_API)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TimeApiService::class.java)
    }
}
