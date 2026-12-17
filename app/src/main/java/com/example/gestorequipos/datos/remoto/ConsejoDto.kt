package com.example.gestorequipos.datos.remoto

import com.example.gestorequipos.modelo.Consejo
import com.google.gson.annotations.SerializedName

// DTO = "objeto de transferencia": tiene la MISMA forma que el JSON que manda la API.
// La API responde así:  {"slip": {"id": 117, "advice": "..."}}

/** La caja de afuera del JSON: solo trae la llave "slip". */
data class RespuestaConsejoDto(
    @SerializedName("slip") val slip: ConsejoDto
)

/** Lo que va dentro de "slip". @SerializedName dice qué llave del JSON llena cada campo. */
data class ConsejoDto(
    @SerializedName("id") val id: Int,
    @SerializedName("advice") val consejo: String
)

/** Mapper: pasa del DTO (forma de la API) al Model (forma que usa la app). */
fun ConsejoDto.toModel() = Consejo(id = id, texto = consejo)
