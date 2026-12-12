package com.example.gestorequipos

import com.example.gestorequipos.datos.remoto.ApiNube
import com.example.gestorequipos.datos.remoto.BaseDatosNube
import com.example.gestorequipos.datos.remoto.PeticionSQL
import com.example.gestorequipos.datos.remoto.RespuestaNube
import com.example.gestorequipos.datos.remoto.Sentencia
import com.example.gestorequipos.datos.remoto.UsuarioRemoto
import com.example.gestorequipos.datos.repositorio.aEntidad
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.TipoPlan
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

/** SQL que se manda a SQLite Cloud (sin internet: la API es falsa). */
class BaseDatosNubeTest {

    @Test
    fun losValoresSeEscribenComoLiteralesSeguros() {
        val sql = Sentencia(
            "INSERT INTO t VALUES (?, ?, ?, ?, ?, ?)",
            "o'neil'); DROP TABLE usuarios; --", 3, true, null, TipoPlan.PREMIUM, LocalDate.of(2026, 12, 12)
        ).aSql()
        assertEquals(
            "INSERT INTO t VALUES ('o''neil''); DROP TABLE usuarios; --', 3, 1, NULL, 'PREMIUM', '2026-12-12')",
            sql
        )
    }

    @Test
    fun siFaltanOSobranValoresEsUnError() {
        assertThrows(IllegalArgumentException::class.java) { Sentencia("SELECT ?, ?", 1).aSql() }
        assertThrows(IllegalArgumentException::class.java) { Sentencia("SELECT ?", 1, 2).aSql() }
    }

    @Test
    fun variasSentenciasVanEnUnaTransaccion() = runBlocking {
        val api = ApiNubeFalsa("[]")
        BaseDatosNube(api).ejecutar(Sentencia("DELETE FROM a WHERE id = ?", "x"), Sentencia("DELETE FROM b"))
        assertEquals("BEGIN; DELETE FROM a WHERE id = 'x'; DELETE FROM b; COMMIT;", api.enviadas.single())
    }

    @Test
    fun lasFilasSeConviertenEnObjetos() = runBlocking {
        val api = ApiNubeFalsa(
            """[{"id":"uid1","nombre":"Ana","correo":"ana@ejemplo.com","plan":"PREMIUM","estilo_avatar":"BOTTTS"}]"""
        )
        val filas = BaseDatosNube(api).consultar<UsuarioRemoto>("SELECT * FROM usuarios WHERE id = ?", "uid1")
        assertEquals("SELECT * FROM usuarios WHERE id = 'uid1'", api.enviadas.single())
        val usuario = filas.single().aEntidad()
        assertEquals(TipoPlan.PREMIUM, usuario.plan)
        assertEquals(EstiloAvatar.BOTTTS, usuario.estiloAvatar)
    }

    @Test
    fun unPlanDesconocidoDeLaNubeQuedaComoGratis() {
        val remoto = UsuarioRemoto("uid1", "Ana", "ana@ejemplo.com", plan = "ORO", estiloAvatar = "NUEVO")
        assertEquals(TipoPlan.GRATIS, remoto.aEntidad().plan)
        assertEquals(EstiloAvatar.ADVENTURER, remoto.aEntidad().estiloAvatar)
    }
}

/** Responde siempre [respuesta] (el JSON de `data`) y guarda el SQL recibido. */
private class ApiNubeFalsa(private val respuesta: String) : ApiNube {
    val enviadas = mutableListOf<String>()

    override suspend fun ejecutar(peticion: PeticionSQL): RespuestaNube {
        enviadas += peticion.sql
        return RespuestaNube(JsonParser.parseString(respuesta))
    }
}
