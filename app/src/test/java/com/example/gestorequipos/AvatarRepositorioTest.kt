package com.example.gestorequipos

import com.example.gestorequipos.datos.local.dao.AvatarDao
import com.example.gestorequipos.datos.local.dao.UsuarioDao
import com.example.gestorequipos.datos.local.entidades.AvatarEntity
import com.example.gestorequipos.datos.local.entidades.UsuarioEntity
import com.example.gestorequipos.datos.remoto.DiceBearApi
import com.example.gestorequipos.datos.remoto.FilaHistorialRemota
import com.example.gestorequipos.datos.remoto.PeticionSQL
import com.example.gestorequipos.datos.remoto.RespuestaSQLiteCloud
import com.example.gestorequipos.datos.remoto.SQLiteCloudApi
import com.example.gestorequipos.datos.repositorio.AvatarRepositorio
import com.example.gestorequipos.datos.repositorio.HistorialAvatarRepositorio
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.TipoPlan
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.time.ZoneOffset

/** Regla de la caché de avatares, con un DAO y una API falsos (sin Room ni internet). */
class AvatarRepositorioTest {

    private val usuario = Usuario("u1", "Ana", "ana@ejemplo.com", TipoPlan.GRATIS, EstiloAvatar.BOTTTS)
    private val imagenVieja = byteArrayOf(1, 2, 3)
    private val imagenNueva = byteArrayOf(9, 9)

    private val dao = AvatarDaoFalso()
    private val api = DiceBearApiFalsa(imagenNueva)
    private val nube = SQLiteCloudApiFalsa()
    private val repositorio = AvatarRepositorio(
        dao,
        UsuarioDaoFalso(),
        api,
        HistorialAvatarRepositorio(nube, zona = ZoneOffset.UTC),
        ahora = { 1_000L }
    )

    @Test
    fun siEstaEnCacheConElMismoEstiloNoUsaInternet() = runBlocking {
        dao.guardar(AvatarEntity("u1", "bottts", usuario.correo, imagenVieja, descargadoEn = 0))

        assertArrayEquals(imagenVieja, repositorio.obtener(usuario))
        assertEquals(0, api.llamadas)
    }

    @Test
    fun siCambioElEstiloDescargaYGuardaConElCorreoComoSemilla() = runBlocking {
        dao.guardar(AvatarEntity("u1", "lorelei", usuario.correo, imagenVieja, descargadoEn = 0))

        assertArrayEquals(imagenNueva, repositorio.obtener(usuario))
        assertEquals(1, api.llamadas)
        assertEquals("bottts" to "ana@ejemplo.com", api.ultimaPeticion)
        val guardado = dao.buscar("u1")!!
        assertEquals("bottts", guardado.estilo)
        assertEquals(1_000L, guardado.descargadoEn)
        assertArrayEquals(imagenNueva, guardado.imagen)
    }

    @Test
    fun sinInternetDevuelveLaImagenVieja() = runBlocking {
        dao.guardar(AvatarEntity("u1", "lorelei", usuario.correo, imagenVieja, descargadoEn = 0))
        api.error = IOException("sin internet")

        assertArrayEquals(imagenVieja, repositorio.obtener(usuario))
        assertEquals("lorelei", dao.buscar("u1")!!.estilo) // la caché no se tocó
    }

    @Test
    fun sinInternetYSinCacheDevuelveNull() = runBlocking {
        api.error = IOException("sin internet")

        assertNull(repositorio.obtener(usuario))
        assertNull(dao.buscar("u1"))
    }

    @Test
    fun elHistorialDeLaNubeAnotaElEstiloActualYEscapaElCorreo() = runBlocking {
        val conComilla = usuario.copy(correo = "o'brien@ejemplo.com")
        nube.filas += FilaHistorialRemota(1, conComilla.correo, "LORELEI", "2026-12-01T10:00:00Z")

        val historial = repositorio.historial(conComilla)!!

        // El último de la nube era Ilustración y ahora usa Robot: se anotó Robot primero.
        assertEquals(listOf(EstiloAvatar.BOTTTS, EstiloAvatar.LORELEI), historial.map { it.estilo })
        assertEquals("INSERT INTO historial_avatares (correo, estilo) VALUES ('o''brien@ejemplo.com', 'BOTTTS')", nube.ejecutadas.single())
        assertEquals(10, historial[1].desde.hour)
    }

    @Test
    fun alCambiarElEstiloNoSeAnotaDosVeces() = runBlocking {
        // Al cambiar el estilo, el perfil se recarga a la vez con el usuario ya actualizado.
        val conLorelei = usuario.copy(estiloAvatar = EstiloAvatar.LORELEI)
        coroutineScope {
            launch { repositorio.cambiarEstilo(usuario, EstiloAvatar.LORELEI) }
            launch { repositorio.historial(conLorelei) }
        }

        assertEquals(listOf("LORELEI"), nube.filas.map { it.estilo })
    }

    @Test
    fun sinInternetElHistorialEsNull() = runBlocking {
        nube.error = IOException("sin internet")

        assertNull(repositorio.historial(usuario))
    }
}

/** Nube falsa: guarda las filas en una lista y entiende solo el SELECT y el INSERT del repositorio. */
private class SQLiteCloudApiFalsa : SQLiteCloudApi {
    val filas = mutableListOf<FilaHistorialRemota>()
    val ejecutadas = mutableListOf<String>()
    var error: IOException? = null

    override suspend fun consultar(sql: String, baseDatos: String): RespuestaSQLiteCloud<List<FilaHistorialRemota>> {
        delay(10) // como una petición de red: mientras espera corren otras corrutinas
        error?.let { throw it }
        return RespuestaSQLiteCloud(filas.sortedWith(compareByDescending<FilaHistorialRemota> { it.desde }.thenByDescending { it.id }))
    }

    override suspend fun ejecutar(peticion: PeticionSQL): RespuestaSQLiteCloud<Any> {
        delay(50) // escribir tarda más que leer
        error?.let { throw it }
        ejecutadas += peticion.sql
        val valores = Regex("VALUES \\('(.*)', '(.*)'\\)").find(peticion.sql)!!.groupValues
        filas += FilaHistorialRemota(filas.size + 1L, valores[1].replace("''", "'"), valores[2], "2026-12-07T12:00:00Z")
        return RespuestaSQLiteCloud("OK")
    }
}

private class AvatarDaoFalso : AvatarDao {
    private val filas = MutableStateFlow<Map<String, AvatarEntity>>(emptyMap())

    override fun observar(usuarioId: String): Flow<AvatarEntity?> = filas.map { it[usuarioId] }
    override suspend fun buscar(usuarioId: String): AvatarEntity? = filas.value[usuarioId]
    override suspend fun guardar(avatar: AvatarEntity) {
        filas.value = filas.value + (avatar.usuarioId to avatar)
    }
    override suspend fun borrarViejos(antesDe: Long) {
        filas.value = filas.value.filterValues { it.descargadoEn >= antesDe }
    }
}

private class DiceBearApiFalsa(private val imagen: ByteArray) : DiceBearApi {
    var llamadas = 0
    var ultimaPeticion: Pair<String, String>? = null
    var error: Exception? = null

    override suspend fun avatar(estilo: String, semilla: String, tamano: Int): ResponseBody {
        llamadas++
        ultimaPeticion = estilo to semilla
        error?.let { throw it }
        return imagen.toResponseBody()
    }
}

/** Solo hace falta para construir el repositorio; estas pruebas no lo usan. */
private class UsuarioDaoFalso : UsuarioDao {
    override suspend fun insertar(usuario: UsuarioEntity) = Unit
    override suspend fun insertarTodos(usuarios: List<UsuarioEntity>) = Unit
    override suspend fun buscarPorCorreo(correo: String): UsuarioEntity? = null
    override suspend fun buscarPorId(id: String): UsuarioEntity? = null
    override fun observarPorId(id: String): Flow<UsuarioEntity?> = MutableStateFlow(null)
    override fun observarPorCorreo(correo: String): Flow<UsuarioEntity?> = MutableStateFlow(null)
    override suspend fun insertarSiNoExiste(usuario: UsuarioEntity) = Unit
    override suspend fun actualizarNombre(correo: String, nombre: String) = Unit
    override suspend fun contar(): Int = 0
    override suspend fun actualizarPlan(id: String, plan: TipoPlan) = Unit
    override suspend fun actualizarEstiloAvatar(id: String, estilo: EstiloAvatar) = Unit
}
