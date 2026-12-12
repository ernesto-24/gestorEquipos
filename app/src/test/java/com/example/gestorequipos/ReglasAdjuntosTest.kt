package com.example.gestorequipos

import com.example.gestorequipos.datos.repositorio.TareaRepositorio
import com.example.gestorequipos.modelo.AdjuntoNuevo
import com.example.gestorequipos.modelo.ReglasAdjuntos
import com.example.gestorequipos.modelo.ReglasAdjuntos.MAXIMO_BYTES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas de los adjuntos y armado de sus sentencias (sin internet). */
class ReglasAdjuntosTest {

    private fun archivoDe(bytes: Int) = AdjuntoNuevo.Archivo("x.bin", "application/octet-stream", ByteArray(bytes))

    // --- validarArchivo ---

    @Test
    fun cincoMegasJustosCaben() {
        assertNull(ReglasAdjuntos.validarArchivo(MAXIMO_BYTES.toLong(), emptyList()))
    }

    @Test
    fun unByteMasDeCincoMegasNoCabe() {
        val error = ReglasAdjuntos.validarArchivo(MAXIMO_BYTES + 1L, emptyList())
        assertNotNull(error)
        assertTrue(error!!.endsWith("el máximo es 5 MB"))
    }

    @Test
    fun dosDeTresMegasNoCabenJuntos() {
        val tresMegas = 3 * 1024 * 1024
        assertEquals(
            "Los archivos de una entrega suman como máximo 5 MB",
            ReglasAdjuntos.validarArchivo(tresMegas.toLong(), listOf(archivoDe(tresMegas)))
        )
    }

    @Test
    fun lasNotasYEnlacesNoCuentanParaElTamano() {
        val yaAgregados = listOf(AdjuntoNuevo.Nota("hola"), AdjuntoNuevo.Enlace("https://a.b"))
        assertNull(ReglasAdjuntos.validarArchivo(MAXIMO_BYTES.toLong(), yaAgregados))
    }

    @Test
    fun unArchivoVacioNoSeAgrega() {
        assertEquals("El archivo está vacío", ReglasAdjuntos.validarArchivo(0L, emptyList()))
    }

    // --- normalizarEnlace ---

    @Test
    fun aUnEnlaceSinEsquemaSeLeAgregaHttps() {
        assertEquals("https://github.com/equipo", ReglasAdjuntos.normalizarEnlace("github.com/equipo"))
        assertEquals("https://github.com", ReglasAdjuntos.normalizarEnlace("  github.com  "))
    }

    @Test
    fun unEnlaceHttpQuedaIgual() {
        assertEquals("http://a.b", ReglasAdjuntos.normalizarEnlace("http://a.b"))
        assertEquals("HTTPS://a.b", ReglasAdjuntos.normalizarEnlace("HTTPS://a.b"))
    }

    @Test
    fun losEnlacesInvalidosDanNull() {
        listOf("hola", "https://", "ftp://x.com", "mi sitio.com", "", "   ").forEach { texto ->
            assertNull("«$texto» no debería ser válido", ReglasAdjuntos.normalizarEnlace(texto))
        }
    }

    // --- formatoTamano ---

    @Test
    fun formatoDeTamanos() {
        assertEquals("850 B", ReglasAdjuntos.formatoTamano(850))
        assertEquals("12 KB", ReglasAdjuntos.formatoTamano(12_288))
        assertEquals("1,2 MB", ReglasAdjuntos.formatoTamano(1_258_291))
        assertEquals("5,0 MB", ReglasAdjuntos.formatoTamano(MAXIMO_BYTES.toLong()))
    }

    // --- nombreSeguro ---

    @Test
    fun elNombreSeguroNoTieneBarras() {
        val nombre = ReglasAdjuntos.nombreSeguro("../../x.pdf")
        assertFalse(nombre.contains('/'))
        assertFalse(nombre.contains('\\'))
        assertEquals("....x.pdf", nombre)
        assertFalse(ReglasAdjuntos.nombreSeguro("a\\b\u0000c.txt").contains('\\'))
    }

    @Test
    fun unNombreVacioQuedaComoArchivo() {
        assertEquals("archivo", ReglasAdjuntos.nombreSeguro(""))
        assertEquals("archivo", ReglasAdjuntos.nombreSeguro(" / "))
    }

    @Test
    fun unNombreLargoSeRecortaConservandoLaExtension() {
        val nombre = ReglasAdjuntos.nombreSeguro("a".repeat(300) + ".pdf")
        assertEquals(100, nombre.length)
        assertTrue(nombre.endsWith(".pdf"))
    }

    // --- TareaRepositorio.sentenciasDeAdjuntos ---

    @Test
    fun lasSentenciasDeLosAdjuntosLlevanElArchivoEnBase64() {
        var contador = 0
        val sentencias = TareaRepositorio.sentenciasDeAdjuntos(
            entregaId = "e1",
            adjuntos = listOf(
                AdjuntoNuevo.Archivo("datos.bin", "application/octet-stream", byteArrayOf(1, 2, 3)),
                AdjuntoNuevo.Enlace("github.com/equipo"),
                AdjuntoNuevo.Nota("Una nota")
            ),
            nuevoId = { "id${++contador}" }
        ).map { it.aSql() }

        assertEquals(4, sentencias.size)
        // id1 es el archivo, id2 su adjunto, id3 el enlace, id4 la nota.
        assertEquals(
            "INSERT INTO archivos (id, nombre, tipo_mime, tamano, datos) VALUES ('id1', 'datos.bin', 'application/octet-stream', 3, 'AQID')",
            sentencias[0]
        )
        assertEquals(
            "INSERT INTO adjuntos (id, entrega_id, tipo, contenido, archivo_id) VALUES ('id2', 'e1', 'ARCHIVO', 'datos.bin', 'id1')",
            sentencias[1]
        )
        assertEquals(
            "INSERT INTO adjuntos (id, entrega_id, tipo, contenido, archivo_id) VALUES ('id3', 'e1', 'ENLACE', 'https://github.com/equipo', NULL)",
            sentencias[2]
        )
        assertEquals(
            "INSERT INTO adjuntos (id, entrega_id, tipo, contenido, archivo_id) VALUES ('id4', 'e1', 'NOTA', 'Una nota', NULL)",
            sentencias[3]
        )
    }
}
