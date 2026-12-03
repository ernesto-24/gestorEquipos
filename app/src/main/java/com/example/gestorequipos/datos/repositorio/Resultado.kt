package com.example.gestorequipos.datos.repositorio

/** Resultado de una operación que puede fallar por una regla de negocio. */
sealed interface Resultado<out T> {
    data class Exito<T>(val dato: T) : Resultado<T>
    data class Error(val mensaje: String) : Resultado<Nothing>
}
