package com.example.gestorequipos.remote.timeapi

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class HoraActualDto(
    @SerializedName("date_time") val fechaHora: String?,
    @SerializedName("date") val fecha: String?,
    @SerializedName("time") val hora: String?,
    @SerializedName("day_of_week") val diaDeLaSemana: String?,
    @SerializedName("dst_active") val horarioDeVeranoActivo: Boolean?,
    @SerializedName("timezone") val zonaHoraria: String?,
    @SerializedName("utc_offset_seconds") val desfaseUtcSegundos: Int?
)
