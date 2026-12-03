package com.example.gestorequipos

import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.datos.repositorio.CalculadoraInforme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculadoraInformeTest {

    @Test
    fun informeDelProyectoConRecompensas() {
        val informe = CalculadoraInforme.calcular(DatosEjemplo.proyectoReciclaje).associateBy { it.usuario.id }

        // Camila: "Diseñar pantallas" (L = 3) hecha a tiempo → 30 puntos, racha 1
        val camila = informe.getValue(DatosEjemplo.camila.id)
        assertEquals(1, camila.tareasHechas)
        assertEquals(100.0, camila.porcentajeATiempo, 0.0)
        assertEquals(30, camila.puntos)
        assertEquals(1, camila.racha)

        // Ana: "Historias de usuario" (M = 2) hecha tarde → 10 puntos, racha 0
        val ana = informe.getValue(DatosEjemplo.ana.id)
        assertEquals(0.0, ana.porcentajeATiempo, 0.0)
        assertEquals(10, ana.puntos)
        assertEquals(0, ana.racha)
    }

    @Test
    fun sinRecompensasNoHayPuntosNiRacha() {
        val informe = CalculadoraInforme.calcular(DatosEjemplo.proyectoEnsayo)
        informe.forEach {
            assertNull(it.puntos)
            assertNull(it.racha)
        }
    }
}
