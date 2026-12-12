package com.example.gestorequipos

import com.example.gestorequipos.datos.remoto.ApiNube
import com.example.gestorequipos.datos.remoto.BaseDatosNube
import com.example.gestorequipos.datos.remoto.PeticionSQL
import com.example.gestorequipos.datos.remoto.RespuestaNube
import com.example.gestorequipos.datos.remoto.UsuariosNube
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Búsqueda de usuarios para agregarlos a un proyecto (sin internet: la API es falsa). */
class BuscarUsuariosTest {

    @Test
    fun elPatronBuscaEnCualquierParte() {
        assertEquals("%ana%", UsuariosNube.patronLike("ana"))
    }

    @Test
    fun elPatronRecortaEspaciosYEscapaLosComodines() {
        // El espacio del medio se conserva: solo se recortan los extremos.
        assertEquals("%50\\% \\_x\\\\%", UsuariosNube.patronLike(" 50% _x\\ "))
    }

    @Test
    fun laBusquedaMandaElPatronEscapadoYExcluyeALosMiembros() = runBlocking {
        val api = ApiNubeFalsaBusqueda(
            """[{"id":"uid3","nombre":"Ana Torres","correo":"ana@ejemplo.com","plan":"GRATIS","estilo_avatar":"LORELEI"}]"""
        )
        val encontrados = UsuariosNube(BaseDatosNube(api)).buscar(" 50%", "proyecto-1")

        val sql = api.enviadas.single()
        assertTrue(sql, sql.contains("nombre LIKE '%50\\%%' ESCAPE '\\'"))
        assertTrue(sql, sql.contains("correo LIKE '%50\\%%' ESCAPE '\\'"))
        assertTrue(sql, sql.contains("SELECT usuario_id FROM miembros WHERE proyecto_id = 'proyecto-1'"))
        assertTrue(sql, sql.contains("LIMIT 20"))
        assertEquals("Ana Torres", encontrados.single().nombre)
    }
}

/** Responde siempre [respuesta] (el JSON de `data`) y guarda el SQL recibido. */
private class ApiNubeFalsaBusqueda(private val respuesta: String) : ApiNube {
    val enviadas = mutableListOf<String>()

    override suspend fun ejecutar(peticion: PeticionSQL): RespuestaNube {
        enviadas += peticion.sql
        return RespuestaNube(JsonParser.parseString(respuesta))
    }
}
