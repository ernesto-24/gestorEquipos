package com.example.gestorequipos

import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.modelo.NivelNuevo
import com.example.gestorequipos.modelo.ReglasPlantillas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReglasPlantillasTest {

    private val niveles = listOf(NivelNuevo("S", 1), NivelNuevo("M", 2))

    private fun validar(vararg niveles: NivelNuevo) = ReglasPlantillas.validar("Puntos", niveles.toList())

    @Test
    fun unaPlantillaValidaNoTieneError() {
        assertNull(ReglasPlantillas.validar("Puntos", niveles))
    }

    @Test
    fun elNombreEsObligatorioYCorto() {
        assertEquals("Escribe el nombre de la plantilla", ReglasPlantillas.validar("   ", niveles))
        assertEquals("El nombre puede tener hasta 40 caracteres", ReglasPlantillas.validar("a".repeat(41), niveles))
        assertNull(ReglasPlantillas.validar("a".repeat(40), niveles))
    }

    @Test
    fun necesitaEntreDosYOchoNiveles() {
        val error = "Una plantilla necesita entre 2 y 8 niveles"
        assertEquals(error, validar(NivelNuevo("S", 1)))
        assertEquals(error, ReglasPlantillas.validar("P", (1..9).map { NivelNuevo("N$it", it) }))
        assertNull(ReglasPlantillas.validar("P", (1..8).map { NivelNuevo("N$it", it) }))
    }

    @Test
    fun lasEtiquetasSonCortasYDistintas() {
        val error = "Cada nivel necesita una etiqueta de hasta 10 caracteres"
        assertEquals(error, validar(NivelNuevo(" ", 1), NivelNuevo("M", 2)))
        assertEquals(error, validar(NivelNuevo("a".repeat(11), 1), NivelNuevo("M", 2)))
        assertEquals("Hay dos niveles con la etiqueta «m»", validar(NivelNuevo("M", 1), NivelNuevo(" m ", 2)))
    }

    @Test
    fun losValoresEstanEnRangoYNoSeRepiten() {
        assertEquals(
            "El valor de «M» debe ser un número entero del 1 al 100",
            validar(NivelNuevo("S", 1), NivelNuevo("M", 0))
        )
        assertEquals("Dos niveles no pueden valer lo mismo", validar(NivelNuevo("S", 2), NivelNuevo("M", 2)))
    }

    @Test
    fun losErroresSalenEnOrden() {
        assertEquals("Escribe el nombre de la plantilla", ReglasPlantillas.validar("", listOf(NivelNuevo("", 0))))
        assertEquals("Una plantilla necesita entre 2 y 8 niveles", validar(NivelNuevo("", 0)))
        assertEquals(
            "Cada nivel necesita una etiqueta de hasta 10 caracteres",
            validar(NivelNuevo("", 0), NivelNuevo("M", 0))
        )
        assertEquals("Hay dos niveles con la etiqueta «M»", validar(NivelNuevo("M", 0), NivelNuevo("M", 0)))
        assertEquals(
            "El valor de «S» debe ser un número entero del 1 al 100",
            validar(NivelNuevo("S", 0), NivelNuevo("M", 0))
        )
    }

    @Test
    fun leerValorSoloAceptaEnterosDelUnoAlCien() {
        assertEquals(5, ReglasPlantillas.leerValor(" 5 "))
        listOf("0", "101", "2.5", "x", "").forEach { assertNull(it, ReglasPlantillas.leerValor(it)) }
    }

    @Test
    fun ordenarRecortaYOrdenaPorValor() {
        assertEquals(
            listOf(NivelNuevo("S", 1), NivelNuevo("L", 5)),
            ReglasPlantillas.ordenar(listOf(NivelNuevo(" L ", 5), NivelNuevo("S ", 1)))
        )
    }

    @Test
    fun elResumenMuestraCadaNivel() {
        assertEquals("S=1 · M=2 · L=3 · XL=5", ReglasPlantillas.resumen(DatosEjemplo.plantillaTallas))
    }
}
