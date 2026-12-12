package com.example.gestorequipos

import com.example.gestorequipos.modelo.ValidacionFechas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Fechas escritas a mano: lectura y reglas de ciclos y fechas límite (con "hoy" fijo). */
class ValidacionFechasTest {

    private val hoy = LocalDate.of(2027, 3, 10)

    private fun fecha(mes: Int, dia: Int, anio: Int = 2027) = LocalDate.of(anio, mes, dia)

    @Test
    fun leeFechasConYSinCeros() {
        assertEquals(fecha(3, 1), ValidacionFechas.leerFecha("01/03/2027"))
        assertEquals(fecha(3, 1), ValidacionFechas.leerFecha("1/3/2027"))
        assertEquals(fecha(3, 1), ValidacionFechas.leerFecha(" 1/3/2027 "))
    }

    @Test
    fun rechazaFechasQueNoExistenOConOtroFormato() {
        assertNull(ValidacionFechas.leerFecha("31/02/2027"))
        assertNull(ValidacionFechas.leerFecha("29/02/2027")) // 2027 no es bisiesto
        assertNull(ValidacionFechas.leerFecha("2027-03-01"))
        assertNull(ValidacionFechas.leerFecha("hola"))
        assertNull(ValidacionFechas.leerFecha(""))
    }

    @Test
    fun cicloConFinAntesDelInicio() {
        assertEquals(
            "La fecha de fin no puede ser antes del inicio",
            ValidacionFechas.validarCiclo(inicio = fecha(4, 10), fin = fecha(4, 1), hoy = hoy)
        )
    }

    @Test
    fun cicloQueYaTermino() {
        assertEquals(
            "La fecha de fin ya pasó",
            ValidacionFechas.validarCiclo(inicio = fecha(2, 1), fin = fecha(3, 9), hoy = hoy)
        )
    }

    @Test
    fun cicloQueEmpiezaEnMasDeUnAnio() {
        assertEquals(
            "El ciclo tiene que empezar dentro del próximo año",
            ValidacionFechas.validarCiclo(inicio = fecha(3, 11, 2028), fin = fecha(4, 1, 2028), hoy = hoy)
        )
    }

    @Test
    fun cicloDeMasDeUnAnio() {
        assertEquals(
            "Un ciclo puede durar como máximo un año",
            ValidacionFechas.validarCiclo(inicio = fecha(3, 10), fin = fecha(3, 11, 2028), hoy = hoy)
        )
    }

    @Test
    fun cicloCorrectoQueYaEmpezo() {
        assertNull(ValidacionFechas.validarCiclo(inicio = fecha(3, 1), fin = fecha(3, 31), hoy = hoy))
    }

    @Test
    fun fechaLimiteQueYaPaso() {
        assertEquals(
            "La fecha límite ya pasó",
            ValidacionFechas.validarFechaLimite(fecha(3, 9), inicioCiclo = fecha(3, 1), finCiclo = fecha(3, 31), hoy = hoy)
        )
    }

    @Test
    fun fechaLimiteDespuesDelCiclo() {
        val mensaje = ValidacionFechas.validarFechaLimite(fecha(4, 5), inicioCiclo = fecha(3, 1), finCiclo = fecha(3, 31), hoy = hoy)
        assertEquals("La fecha límite tiene que estar dentro del ciclo (del 01/03/2027 al 31/03/2027)", mensaje)
        assertTrue(mensaje!!.contains("01/03/2027") && mensaje.contains("31/03/2027"))
    }

    @Test
    fun fechaLimiteCorrecta() {
        assertNull(ValidacionFechas.validarFechaLimite(fecha(3, 20), inicioCiclo = fecha(3, 1), finCiclo = fecha(3, 31), hoy = hoy))
    }
}
