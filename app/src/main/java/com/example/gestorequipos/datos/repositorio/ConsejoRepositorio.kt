package com.example.gestorequipos.datos.repositorio

import com.example.gestorequipos.datos.remoto.ConsejoApi
import com.example.gestorequipos.datos.remoto.toModel
import com.example.gestorequipos.modelo.Consejo

/**
 * Repositorio: el ViewModel le pide datos sin saber de dónde salen.
 * Aquí se llama a la API y se convierte el DTO en Model.
 */
class ConsejoRepositorio(private val api: ConsejoApi) {

    /** Pide un consejo nuevo. Si no hay internet lanza una excepción (el ViewModel la atrapa). */
    suspend fun obtenerConsejo(): Consejo =
        api.obtenerConsejo().slip.toModel()
}
