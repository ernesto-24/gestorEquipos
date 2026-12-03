package com.example.gestorequipos

import com.example.gestorequipos.datos.DatosEjemplo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatosEjemploTest {

    @Test
    fun losIdsNoSeRepiten() {
        val proyectos = DatosEjemplo.proyectos
        val ciclos = proyectos.flatMap { it.ciclos }
        val tareas = ciclos.flatMap { it.tareas }
        val entregas = tareas.flatMap { it.entregas }

        listOf(
            DatosEjemplo.usuarios.map { it.id },
            proyectos.map { it.id },
            ciclos.map { it.id },
            tareas.map { it.id },
            entregas.map { it.id }
        ).forEach { ids -> assertEquals(ids.size, ids.toSet().size) }
    }

    @Test
    fun elUsuarioActualEsMiembroDeSusProyectos() {
        val actual = DatosEjemplo.usuarioActual
        assertTrue(DatosEjemplo.proyectos.all { actual in it.miembros })
    }
}
