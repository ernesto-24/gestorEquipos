package com.example.gestorequipos.remote.timeapi

import retrofit2.http.GET
import retrofit2.http.Query

interface TimeApiService {

    @GET("api/v1/time/current/zone")
    suspend fun obtenerHoraActual(
        @Query("timezone") zonaHoraria: String = "America/La_Paz"
    ): HoraActualDto
}
