package com.example.gestorequipos

import com.example.gestorequipos.modelo.TipoPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Límites de proyectos de cada plan. */
class PlanesTest {

    @Test
    fun planGratisPermiteHastaTresProyectos() {
        assertEquals(3, TipoPlan.GRATIS.maxProyectos)
    }

    @Test
    fun planPremiumNoTieneLimiteDeProyectos() {
        assertNull(TipoPlan.PREMIUM.maxProyectos)
    }
}
