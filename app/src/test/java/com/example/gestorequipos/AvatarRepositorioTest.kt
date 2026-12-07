package com.example.gestorequipos

import com.example.gestorequipos.datos.local.dao.AvatarDao
import com.example.gestorequipos.datos.local.dao.HistorialAvatarDao
import com.example.gestorequipos.datos.local.dao.UsuarioDao
import com.example.gestorequipos.datos.local.entidades.AvatarEntity
import com.example.gestorequipos.datos.local.entidades.HistorialAvatarEntity
import com.example.gestorequipos.datos.local.entidades.UsuarioEntity
import com.example.gestorequipos.datos.remoto.DiceBearApi
import com.example.gestorequipos.datos.repositorio.AvatarRepositorio
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.TipoPlan
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

/** Regla de la caché de avatares, con un DAO y una API falsos (sin Room ni internet). */
class AvatarRepositorioTest {

    private val usuario = Usuario("u1", "Ana", "ana@ejemplo.com", TipoPlan.GRATIS, EstiloAvatar.BOTTTS)
    private val imagenVieja = byteArrayOf(1, 2, 3)
    private val imagenNueva = byteArrayOf(9, 9)

    private val dao = AvatarDaoFalso()
    private val api = DiceBearApiFalsa(imagenNueva)
    private val historialDao = HistorialAvatarDaoFalso()
    private val repositorio = AvatarRepositorio(dao, UsuarioDaoFalso(), api, historialDao, ahora = { 1_000L })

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
    fun elHistorialGuardaCadaEstiloSinRepetir() = runBlocking {
        repositorio.obtener(usuario) // primer avatar: Robot
        repositorio.obtener(usuario) // el mismo estilo no se repite
        repositorio.cambiarEstilo("u1", EstiloAvatar.LORELEI, imagen = imagenVieja)

        val historial = repositorio.historial("u1").first()
        assertEquals(listOf(EstiloAvatar.LORELEI, EstiloAvatar.BOTTTS), historial.map { it.estilo })
        assertArrayEquals(imagenVieja, historial[0].imagen)
        assertArrayEquals(imagenNueva, historial[1].imagen)
    }
}

private class HistorialAvatarDaoFalso : HistorialAvatarDao {
    private val filas = MutableStateFlow<List<HistorialAvatarEntity>>(emptyList())

    // Mismo orden que la consulta real: el más nuevo primero.
    override fun observarDeUsuario(usuarioId: String): Flow<List<HistorialAvatarEntity>> =
        filas.map { lista -> lista.filter { it.usuarioId == usuarioId }.sortedWith(compareByDescending<HistorialAvatarEntity> { it.desde }.thenByDescending { it.id }) }

    override suspend fun ultimo(usuarioId: String): HistorialAvatarEntity? = observarDeUsuario(usuarioId).first().firstOrNull()
    override suspend fun insertar(entrada: HistorialAvatarEntity) {
        filas.value = filas.value + entrada.copy(id = filas.value.size + 1L)
    }
    override suspend fun ponerImagen(id: Long, imagen: ByteArray) {
        filas.value = filas.value.map { if (it.id == id) it.copy(imagen = imagen) else it }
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
    override suspend fun contar(): Int = 0
    override suspend fun actualizarPlan(id: String, plan: TipoPlan) = Unit
    override suspend fun actualizarEstiloAvatar(id: String, estilo: EstiloAvatar) = Unit
}
