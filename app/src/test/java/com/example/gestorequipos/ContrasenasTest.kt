package com.example.gestorequipos

import com.example.gestorequipos.datos.local.Contrasenas
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrasenasTest {

    @Test
    fun laContrasenaCorrectaCoincideYLaIncorrectaNo() {
        val sal = Contrasenas.nuevaSal()
        val hash = Contrasenas.hash("Ernesto2026!", sal)

        assertTrue(Contrasenas.coincide("Ernesto2026!", sal, hash))
        assertFalse(Contrasenas.coincide("ernesto2026!", sal, hash))
    }

    @Test
    fun laMismaContrasenaConDistintaSalDaOtroHash() {
        assertNotEquals(
            Contrasenas.hash("Prueba2026!", Contrasenas.nuevaSal()),
            Contrasenas.hash("Prueba2026!", Contrasenas.nuevaSal())
        )
    }
}
