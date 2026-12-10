package com.example.gestorequipos

import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Validación del formulario de acceso antes de llamar a Firebase (no necesita internet). */
class ValidacionAccesoTest {

    @Test
    fun correoMalEscritoNoLlegaAFirebase() {
        assertEquals("Escribe un correo válido", SesionRepositorio.validar("hola", "secreta123"))
    }

    @Test
    fun contrasenaCortaNoLlegaAFirebase() {
        assertEquals(
            "La contraseña debe tener al menos 6 caracteres",
            SesionRepositorio.validar("ana@ejemplo.com", "123")
        )
    }

    @Test
    fun datosBienEscritosPasan() {
        assertNull(SesionRepositorio.validar("ana@ejemplo.com", "secreta123"))
    }
}
