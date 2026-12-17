package com.example.gestorequipos.modelo

/** Model: la nota como la usa la app (la pantalla no sabe nada de Room). */
data class Nota(
    val id: Long,
    val texto: String,
    val creadaEn: Long
)
