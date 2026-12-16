package com.example.gestorequipos

import com.example.gestorequipos.datos.local.dao.CopiaLocal
import com.example.gestorequipos.datos.remoto.AdjuntoRemoto
import com.example.gestorequipos.datos.remoto.CicloRemoto
import com.example.gestorequipos.datos.remoto.EntregaRemota
import com.example.gestorequipos.datos.remoto.FotoNube
import com.example.gestorequipos.datos.remoto.MiembroRemoto
import com.example.gestorequipos.datos.remoto.NivelRemoto
import com.example.gestorequipos.datos.remoto.PlantillaRemota
import com.example.gestorequipos.datos.remoto.ProyectoRemoto
import com.example.gestorequipos.datos.remoto.TareaRemota
import com.example.gestorequipos.datos.remoto.UsuarioRemoto
import com.example.gestorequipos.datos.remoto.VotoRemoto
import com.example.gestorequipos.datos.repositorio.aCopiaLocal
import com.example.gestorequipos.datos.repositorio.pesoVotado
import com.example.gestorequipos.modelo.TipoAdjunto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Conversión de la foto de la nube a filas de Room (sin internet). */
class CopiaDesdeNubeTest {

    private val s = NivelRemoto("n1", "pl1", "S", 1, 1)
    private val m = NivelRemoto("n2", "pl1", "M", 2, 2)
    private val l = NivelRemoto("n3", "pl1", "L", 3, 3)
    private val otraPlantilla = NivelRemoto("x1", "pl2", "Grande", 8, 1)

    private fun voto(usuario: String, nivel: String) = VotoRemoto("t1", usuario, nivel)

    @Test
    fun elPesoEsElNivelMasVotado() {
        val (peso, votos) = pesoVotado(listOf(voto("a", "n1"), voto("b", "n2"), voto("c", "n2")), listOf(s, m, l))
        assertEquals("n2", peso)
        assertEquals(3, votos)
    }

    @Test
    fun enEmpateGanaElNivelMasAlto() {
        assertEquals("n3", pesoVotado(listOf(voto("a", "n3"), voto("b", "n1")), listOf(s, m, l)).first)
    }

    @Test
    fun noCuentanLosVotosDeOtraPlantilla() {
        val (peso, votos) = pesoVotado(listOf(voto("a", "x1")), listOf(s, m, l))
        assertNull(peso)
        assertEquals(0, votos)
    }

    @Test
    fun unUsuarioQueYaNoExisteQuedaComoEliminado() {
        val foto = fotoVacia().copy(
            proyectos = listOf(ProyectoRemoto("p1", "Proyecto", "u1", "pl1", 1)),
            miembros = listOf(MiembroRemoto("p1", "u1"), MiembroRemoto("p1", "u2")),
            usuarios = listOf(UsuarioRemoto("u1", "Ana", "ana@ejemplo.com", "GRATIS", "BOTTTS")),
            plantillas = listOf(PlantillaRemota("pl1", "Tallas", null), PlantillaRemota("pl2", "Otra", "u1")),
            niveles = listOf(s, m, l, otraPlantilla),
            ciclos = listOf(CicloRemoto("c1", "p1", "Meta", "2026-12-12", "2026-12-20", "u2", 0, 0)),
            tareas = listOf(
                TareaRemota("t1", "c1", "Bien", "2026-12-15", "u2", "EN_PROGRESO", 0),
                TareaRemota("t2", "c1", "Fecha rota", "15/12/2026", null, "PENDIENTE", 0)
            ),
            votos = listOf(voto("u1", "n2"), voto("u2", "x1"))
        )
        val copia = foto.aCopiaLocal()

        assertEquals("Usuario eliminado", copia.usuarios.single { it.id == "u2" }.nombre)
        assertEquals(listOf("t1"), copia.tareas.map { it.id }) // la de fecha mal escrita se salta
        assertEquals("n2", copia.tareas.single().pesoId)
        assertEquals(1, copia.tareas.single().cantidadVotos)
        assertEquals(true, copia.proyectos.single().recompensasActivas)
    }

    @Test
    fun laFotoSeLeeDelJsonDeLaNube() {
        val json = """{"proyectos":[{"id":"p1","nombre":"P","creadorId":"u1","plantillaId":null,"recompensasActivas":0}],
            "miembros":[],"usuarios":[],"plantillas":[],"niveles":[],"ciclos":[],"tareas":[],"votos":[],
            "entregas":[],"adjuntos":[]}"""
        val foto = Gson().fromJson(json, FotoNube::class.java)
        assertEquals(fotoVacia().copy(proyectos = listOf(ProyectoRemoto("p1", "P", "u1", null, 0))), foto)
    }

    @Test
    fun losAdjuntosConservanSuArchivoYElTipoViejoPdfEsArchivo() {
        val foto = fotoVacia().copy(
            proyectos = listOf(ProyectoRemoto("p1", "Proyecto", "u1", null, 0)),
            miembros = listOf(MiembroRemoto("p1", "u1")),
            usuarios = listOf(UsuarioRemoto("u1", "Ana", "ana@ejemplo.com", "GRATIS", "BOTTTS")),
            ciclos = listOf(CicloRemoto("c1", "p1", "Meta", "2026-12-12", "2026-12-20", "u1", 0, 0)),
            tareas = listOf(TareaRemota("t1", "c1", "Tarea", "2026-12-15", "u1", "EN_REVISION", 1)),
            entregas = listOf(EntregaRemota("e1", "t1", "u1", "Listo", "2026-12-14T10:00:00", null, null)),
            adjuntos = listOf(
                AdjuntoRemoto("a1", "e1", "ARCHIVO", "informe.pdf", "f1"),
                AdjuntoRemoto("a2", "e1", "PDF", "viejo.pdf", null),
                AdjuntoRemoto("a3", "e1", "RARO", "algo", null)
            )
        )
        val adjuntos = foto.aCopiaLocal().adjuntos.associateBy { it.id }

        assertEquals(TipoAdjunto.ARCHIVO, adjuntos.getValue("a1").tipo)
        assertEquals("f1", adjuntos.getValue("a1").archivoId)
        assertEquals(TipoAdjunto.ARCHIVO, adjuntos.getValue("a2").tipo)
        assertNull(adjuntos.getValue("a2").archivoId)
        assertEquals(TipoAdjunto.NOTA, adjuntos.getValue("a3").tipo)
    }

    @Test
    fun lasPlantillasConservanQuienLasCreo() {
        val copia = fotoVacia().copy(
            plantillas = listOf(
                PlantillaRemota("pl1", "Tallas", null),
                PlantillaRemota("pl2", "Fibonacci", "u1", "Ana")
            )
        ).aCopiaLocal()
        val plantillas = copia.plantillas.associateBy { it.id }

        assertEquals("u1", plantillas.getValue("pl2").creadorId)
        assertEquals("Ana", plantillas.getValue("pl2").creadorNombre)
        assertNull(plantillas.getValue("pl1").creadorId)
        assertNull(plantillas.getValue("pl1").creadorNombre)
    }

    @Test
    fun laTareaConservaSuDescripcion() {
        val tarea = TareaRemota(
            "t1", "c1", "Tarea", "2026-12-15", null, "PENDIENTE", 0,
            descripcion = "Revisar el informe y dejar comentarios"
        )
        val copia = fotoConUnaTarea(tarea).aCopiaLocal()

        assertEquals("Revisar el informe y dejar comentarios", copia.tareas.single().descripcion)
    }

    @Test
    fun unaTareaSinDescripcionQuedaConTextoVacio() {
        val tarea = TareaRemota("t1", "c1", "Tarea", "2026-12-15", null, "PENDIENTE", 0, descripcion = null)
        val copia = fotoConUnaTarea(tarea).aCopiaLocal()

        assertEquals("", copia.tareas.single().descripcion)
    }

    @Test
    fun unProyectoBorradoAManoNoDejaMiembrosNiCiclosHuerfanos() {
        // En la consola se borró solo la fila de "p2": sus miembros, ciclo y tarea siguen en la nube.
        val copia = fotoVacia().copy(
            proyectos = listOf(ProyectoRemoto("p1", "Queda", "u1", null, 0)),
            miembros = listOf(MiembroRemoto("p1", "u1"), MiembroRemoto("p2", "u1"), MiembroRemoto("p2", "u2")),
            usuarios = listOf(UsuarioRemoto("u1", "Ana", "ana@ejemplo.com", "GRATIS", "BOTTTS")),
            ciclos = listOf(
                CicloRemoto("c1", "p1", "Meta", "2026-12-12", "2026-12-20", "u1", 0, 0),
                CicloRemoto("c2", "p2", "Meta", "2026-12-12", "2026-12-20", "u1", 0, 0)
            ),
            tareas = listOf(TareaRemota("t2", "c2", "Huérfana", "2026-12-15", null, "PENDIENTE", 0))
        ).aCopiaLocal()

        assertEquals(listOf("p1"), copia.miembros.map { it.proyectoId })
        assertEquals(listOf("c1"), copia.ciclos.map { it.id })
        assertEquals(emptyList<String>(), copia.tareas.map { it.id })
        assertSinHuerfanos(copia)
    }

    @Test
    fun unaPlantillaBorradaAManoDejaAlProyectoSinEstimacion() {
        // Se borró la plantilla "pl2", que usaba el proyecto, pero no sus niveles.
        val copia = fotoVacia().copy(
            proyectos = listOf(ProyectoRemoto("p1", "Proyecto", "u1", "pl2", 0)),
            miembros = listOf(MiembroRemoto("p1", "u1")),
            usuarios = listOf(UsuarioRemoto("u1", "Ana", "ana@ejemplo.com", "GRATIS", "BOTTTS")),
            plantillas = listOf(PlantillaRemota("pl1", "Tallas", null)),
            niveles = listOf(s, m, l, otraPlantilla),
            ciclos = listOf(CicloRemoto("c1", "p1", "Meta", "2026-12-12", "2026-12-20", "u1", 0, 0)),
            tareas = listOf(TareaRemota("t1", "c1", "Tarea", "2026-12-15", null, "PENDIENTE", 0)),
            votos = listOf(VotoRemoto("t1", "u1", "x1"))
        ).aCopiaLocal()

        assertNull(copia.proyectos.single().plantillaId)
        assertEquals(listOf("n1", "n2", "n3"), copia.niveles.map { it.id })
        assertNull(copia.tareas.single().pesoId)
        assertSinHuerfanos(copia)
    }

    /** Lo mismo que exigen las claves foráneas de Room: si falla, Room no la aceptaría y la app se cerraría. */
    private fun assertSinHuerfanos(copia: CopiaLocal) {
        val usuarios = copia.usuarios.map { it.id }.toSet()
        val plantillas = copia.plantillas.map { it.id }.toSet()
        val niveles = copia.niveles.map { it.id }.toSet()
        val proyectos = copia.proyectos.map { it.id }.toSet()
        val ciclos = copia.ciclos.map { it.id }.toSet()
        val tareas = copia.tareas.map { it.id }.toSet()
        val entregas = copia.entregas.map { it.id }.toSet()
        assertTrue(copia.niveles.all { it.plantillaId in plantillas })
        assertTrue(copia.proyectos.all { it.creadorId in usuarios && (it.plantillaId == null || it.plantillaId in plantillas) })
        assertTrue(copia.miembros.all { it.proyectoId in proyectos && it.usuarioId in usuarios })
        assertTrue(copia.ciclos.all { it.proyectoId in proyectos && it.coordinadorId in usuarios })
        assertTrue(copia.tareas.all {
            it.cicloId in ciclos && (it.responsableId == null || it.responsableId in usuarios) &&
                (it.pesoId == null || it.pesoId in niveles)
        })
        assertTrue(copia.entregas.all { it.tareaId in tareas && it.autorId in usuarios })
        assertTrue(copia.adjuntos.all { it.entregaId in entregas })
    }

    private fun fotoConUnaTarea(tarea: TareaRemota) = fotoVacia().copy(
        proyectos = listOf(ProyectoRemoto("p1", "Proyecto", "u1", null, 0)),
        miembros = listOf(MiembroRemoto("p1", "u1")),
        usuarios = listOf(UsuarioRemoto("u1", "Ana", "ana@ejemplo.com", "GRATIS", "BOTTTS")),
        ciclos = listOf(CicloRemoto("c1", "p1", "Meta", "2026-12-12", "2026-12-20", "u1", 0, 0)),
        tareas = listOf(tarea)
    )

    private fun fotoVacia() = FotoNube(
        proyectos = emptyList(), miembros = emptyList(), usuarios = emptyList(), plantillas = emptyList(),
        niveles = emptyList(), ciclos = emptyList(), tareas = emptyList(), votos = emptyList(),
        entregas = emptyList(), adjuntos = emptyList()
    )
}
