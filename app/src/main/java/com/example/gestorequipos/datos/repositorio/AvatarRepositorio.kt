package com.example.gestorequipos.datos.repositorio

import com.example.gestorequipos.datos.local.dao.AvatarDao
import com.example.gestorequipos.datos.local.dao.HistorialAvatarDao
import com.example.gestorequipos.datos.local.dao.UsuarioDao
import com.example.gestorequipos.datos.local.entidades.AvatarEntity
import com.example.gestorequipos.datos.local.entidades.HistorialAvatarEntity
import com.example.gestorequipos.datos.remoto.DiceBearApi
import com.example.gestorequipos.modelo.EntradaHistorialAvatar
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.io.IOException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Avatares de DiceBear con Room como caché:
 *  1. Si en Room hay una imagen con el mismo estilo que tiene el usuario, se usa sin internet.
 *  2. Si no hay, o el usuario cambió de estilo, se descarga (seed = correo) y se guarda en Room.
 *  3. Si la descarga falla, se devuelve la imagen vieja de Room, o null si nunca se descargó.
 *
 * Además guarda en "historial_avatares" cada estilo que tuvo el usuario, para verlo en su perfil.
 */
class AvatarRepositorio(
    private val avatarDao: AvatarDao,
    private val usuarioDao: UsuarioDao,
    private val api: DiceBearApi,
    private val historialDao: HistorialAvatarDao,
    private val ahora: () -> Long = System::currentTimeMillis
) {

    suspend fun obtener(usuario: Usuario): ByteArray? {
        val estilo = usuario.estiloAvatar.valorApi
        val guardado = avatarDao.buscar(usuario.id)
        if (guardado != null && guardado.estilo == estilo) {
            registrarEnHistorial(usuario.id, usuario.estiloAvatar, guardado.imagen)
            return guardado.imagen
        }

        val descargado = descargar(semilla = usuario.correo, estilo = estilo)
        // Sin imagen del estilo nuevo, igual queda en el historial (sin imagen) y se muestra la vieja.
        registrarEnHistorial(usuario.id, usuario.estiloAvatar, descargado)
        if (descargado == null) return guardado?.imagen
        avatarDao.guardar(AvatarEntity(usuario.id, estilo, usuario.correo, descargado, ahora()))
        return descargado
    }

    /** Avatares que tuvo el usuario, del más nuevo (el actual) al más viejo. */
    fun historial(usuarioId: String): Flow<List<EntradaHistorialAvatar>> =
        historialDao.observarDeUsuario(usuarioId).map { filas ->
            filas.map { fila ->
                EntradaHistorialAvatar(
                    id = fila.id,
                    estilo = fila.estilo,
                    imagen = fila.imagen,
                    desde = LocalDateTime.ofInstant(Instant.ofEpochMilli(fila.desde), ZoneId.systemDefault())
                )
            }
        }

    /** Igual que [obtener], como Flow para usarlo desde un ViewModel. */
    fun avatar(usuario: Usuario): Flow<ByteArray?> = flow { emit(obtener(usuario)) }

    /** Descarga un avatar sin guardarlo, para probar estilos antes de elegir uno. */
    suspend fun previsualizar(semilla: String, estilo: EstiloAvatar): ByteArray? =
        descargar(semilla, estilo.valorApi)

    /**
     * Cambia el estilo del usuario y lo anota en su historial con [imagen] (la vista previa, si la hay).
     * La próxima vez que se pida su avatar se descargará el nuevo.
     */
    suspend fun cambiarEstilo(usuarioId: String, estilo: EstiloAvatar, imagen: ByteArray? = null) {
        usuarioDao.actualizarEstiloAvatar(usuarioId, estilo)
        registrarEnHistorial(usuarioId, estilo, imagen)
    }

    /**
     * Agrega [estilo] al historial si es distinto del último. Si es el mismo y le faltaba la imagen
     * (se eligió sin internet), le pone [imagen].
     */
    private suspend fun registrarEnHistorial(usuarioId: String, estilo: EstiloAvatar, imagen: ByteArray?) {
        val ultimo = historialDao.ultimo(usuarioId)
        when {
            ultimo == null || ultimo.estilo != estilo ->
                historialDao.insertar(HistorialAvatarEntity(usuarioId = usuarioId, estilo = estilo, imagen = imagen, desde = ahora()))
            ultimo.imagen == null && imagen != null -> historialDao.ponerImagen(ultimo.id, imagen)
        }
    }

    private suspend fun descargar(semilla: String, estilo: String): ByteArray? = try {
        api.avatar(estilo = estilo, semilla = semilla).use { it.bytes() }
    } catch (_: IOException) {
        null // sin internet o se acabó el tiempo de espera
    } catch (_: HttpException) {
        null // el servidor respondió con un error
    }
}
