package com.example.gestorequipos

import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.datos.DatosEjemplo.ana
import com.example.gestorequipos.datos.DatosEjemplo.bruno
import com.example.gestorequipos.datos.DatosEjemplo.cicloPrototipo
import com.example.gestorequipos.datos.DatosEjemplo.ernesto
import com.example.gestorequipos.datos.DatosEjemplo.proyectoReciclaje
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.ui.viewmodel.CierreCicloUiState
import com.example.gestorequipos.ui.viewmodel.ProyectoUiState
import com.example.gestorequipos.ui.viewmodel.TareaUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lo que ve cada uno según coordine o no el ciclo: crear y asignar tareas, y cerrar el ciclo. */
class PermisosCoordinadorTest {

    /** El proyecto de ejemplo con su único ciclo (coordinado por bruno) ya cerrado. */
    private val proyectoConCicloCerrado =
        proyectoReciclaje.copy(ciclos = listOf(cicloPrototipo.copy(cerrado = true)))

    private val tareaAbierta = cicloPrototipo.tareas.first { it.estado != EstadoTarea.HECHA }
    private val tareaHecha = cicloPrototipo.tareas.first { it.estado == EstadoTarea.HECHA }

    // --- ProyectoUiState.esCoordinador ---

    @Test
    fun `el coordinador del ciclo abierto es coordinador`() {
        assertTrue(ProyectoUiState(proyecto = proyectoReciclaje, usuario = bruno).esCoordinador)
    }

    @Test
    fun `el creador que no coordina no es coordinador`() {
        assertFalse(ProyectoUiState(proyecto = proyectoReciclaje, usuario = ernesto).esCoordinador)
    }

    @Test
    fun `sin sesion no es coordinador`() {
        assertFalse(ProyectoUiState(proyecto = proyectoReciclaje, usuario = null).esCoordinador)
    }

    @Test
    fun `con el ciclo cerrado nadie es coordinador`() {
        assertFalse(ProyectoUiState(proyecto = proyectoConCicloCerrado, usuario = bruno).esCoordinador)
    }

    // --- TareaUiState.ciclo y puedeAsignar ---

    @Test
    fun `el ciclo de la tarea es el que la contiene`() {
        assertEquals(cicloPrototipo, TareaUiState(tarea = tareaAbierta, proyecto = proyectoReciclaje).ciclo)
    }

    @Test
    fun `el coordinador puede asignar una tarea sin terminar`() {
        assertTrue(TareaUiState(tarea = tareaAbierta, proyecto = proyectoReciclaje, usuario = bruno).puedeAsignar)
    }

    @Test
    fun `otro miembro no puede asignar`() {
        assertFalse(TareaUiState(tarea = tareaAbierta, proyecto = proyectoReciclaje, usuario = ana).puedeAsignar)
    }

    @Test
    fun `una tarea hecha no se puede asignar`() {
        assertFalse(TareaUiState(tarea = tareaHecha, proyecto = proyectoReciclaje, usuario = bruno).puedeAsignar)
    }

    @Test
    fun `con el ciclo cerrado no se puede asignar`() {
        assertFalse(TareaUiState(tarea = tareaAbierta, proyecto = proyectoConCicloCerrado, usuario = bruno).puedeAsignar)
    }

    // --- CierreCicloUiState.puedeCerrar ---

    @Test
    fun `el coordinador puede cerrar el ciclo abierto`() {
        assertTrue(CierreCicloUiState(proyecto = proyectoReciclaje, usuario = bruno).puedeCerrar)
    }

    @Test
    fun `otro miembro no puede cerrar el ciclo`() {
        assertFalse(CierreCicloUiState(proyecto = proyectoReciclaje, usuario = ana).puedeCerrar)
    }

    @Test
    fun `un ciclo cerrado no se puede volver a cerrar`() {
        assertFalse(CierreCicloUiState(proyecto = proyectoConCicloCerrado, usuario = bruno).puedeCerrar)
    }

    @Test
    fun `sin ciclos no hay nada que cerrar`() {
        val sinCiclos = DatosEjemplo.proyectoReciclaje.copy(ciclos = emptyList())
        assertFalse(CierreCicloUiState(proyecto = sinCiclos, usuario = bruno).puedeCerrar)
    }
}
