package com.example.gestorequipos

import com.example.gestorequipos.ui.viewmodel.ProyectoViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/**
 * Prueba la lectura de fechas que hace ProyectoViewModel antes de crear tareas y ciclos.
 * (Probar los flujos con viewModelScope necesitaría kotlinx-coroutines-test, que no está en el proyecto.)
 */
class ProyectoViewModelTest {

    @Test
    fun leeFechasEnFormatoDiaMesAnio() {
        assertEquals(LocalDate.of(2026, 3, 9), ProyectoViewModel.leerFecha("09/03/2026"))
        assertEquals(LocalDate.of(2026, 12, 31), ProyectoViewModel.leerFecha(" 31/12/2026 "))
    }

    @Test
    fun rechazaFechasInvalidas() {
        assertNull(ProyectoViewModel.leerFecha(""))
        assertNull(ProyectoViewModel.leerFecha("2026-03-09"))
        assertNull(ProyectoViewModel.leerFecha("31/02/2026"))
    }
}
