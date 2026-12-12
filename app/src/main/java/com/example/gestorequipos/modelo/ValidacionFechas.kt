package com.example.gestorequipos.modelo

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit

/**
 * Lectura y reglas de las fechas que se escriben a mano (no hay calendario).
 * Lógica pura, sin Android, para poder probarla.
 */
object ValidacionFechas {

    /** Acepta "dd/mm/aaaa" y también sin ceros ("1/3/2027"); STRICT rechaza fechas que no existen (31/02). */
    private val formatoEntrada = DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT)

    private val formatoMensaje = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    /** Un ciclo dura como mucho esto. */
    private const val MAXIMO_DIAS_CICLO = 365L

    /** Convierte el texto en fecha; devuelve null si no es una fecha real. */
    fun leerFecha(texto: String): LocalDate? = try {
        LocalDate.parse(texto.trim(), formatoEntrada)
    } catch (_: DateTimeParseException) {
        null
    }

    /**
     * null si las fechas del ciclo tienen sentido, o el mensaje de error.
     * El inicio sí puede estar en el pasado: a veces se registra un ciclo que ya empezó.
     */
    fun validarCiclo(inicio: LocalDate, fin: LocalDate, hoy: LocalDate): String? = when {
        fin.isBefore(inicio) -> "La fecha de fin no puede ser antes del inicio"
        fin.isBefore(hoy) -> "La fecha de fin ya pasó"
        inicio.isAfter(hoy.plusYears(1)) -> "El ciclo tiene que empezar dentro del próximo año"
        ChronoUnit.DAYS.between(inicio, fin) > MAXIMO_DIAS_CICLO -> "Un ciclo puede durar como máximo un año"
        else -> null
    }

    /** null si la fecha límite de una tarea no pasó y está dentro del ciclo, o el mensaje de error. */
    fun validarFechaLimite(fecha: LocalDate, inicioCiclo: LocalDate, finCiclo: LocalDate, hoy: LocalDate): String? = when {
        fecha.isBefore(hoy) -> "La fecha límite ya pasó"
        fecha.isBefore(inicioCiclo) || fecha.isAfter(finCiclo) ->
            "La fecha límite tiene que estar dentro del ciclo " +
                "(del ${inicioCiclo.format(formatoMensaje)} al ${finCiclo.format(formatoMensaje)})"
        else -> null
    }
}
