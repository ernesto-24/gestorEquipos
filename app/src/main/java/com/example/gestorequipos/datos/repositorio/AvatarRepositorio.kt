package com.example.gestorequipos.datos.repositorio

import com.example.gestorequipos.datos.local.dao.AvatarDao
import com.example.gestorequipos.datos.local.dao.UsuarioDao
import com.example.gestorequipos.datos.local.entidades.AvatarEntity
import com.example.gestorequipos.datos.remoto.DiceBearApi
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException

/**
 * Avatares de DiceBear con Room como caché:
 *  1. Si en Room hay una imagen con el mismo estilo que tiene el usuario, se usa sin internet.
 *  2. Si no hay, o el usuario cambió de estilo, se descarga (seed = correo) y se guarda en Room.
 *  3. Si la descarga falla, se devuelve la imagen vieja de Room, o null si nunca se descargó.
 */
class AvatarRepositorio(
    private val avatarDao: AvatarDao,
    private val usuarioDao: UsuarioDao,
    private val api: DiceBearApi,
    private val ahora: () -> Long = System::currentTimeMillis
) {

    suspend fun obtener(usuario: Usuario): ByteArray? {
        val estilo = usuario.estiloAvatar.valorApi
        val guardado = avatarDao.buscar(usuario.id)
        if (guardado != null && guardado.estilo == estilo) return guardado.imagen

        val descargado = descargar(semilla = usuario.correo, estilo = estilo) ?: return guardado?.imagen
        avatarDao.guardar(AvatarEntity(usuario.id, estilo, usuario.correo, descargado, ahora()))
        return descargado
    }

    /** Igual que [obtener], como Flow para usarlo desde un ViewModel. */
    fun avatar(usuario: Usuario): Flow<ByteArray?> = flow { emit(obtener(usuario)) }

    /** Descarga un avatar sin guardarlo, para probar estilos antes de elegir uno. */
    suspend fun previsualizar(semilla: String, estilo: EstiloAvatar): ByteArray? =
        descargar(semilla, estilo.valorApi)

    /** Cambia el estilo del usuario; la próxima vez que se pida su avatar se descargará el nuevo. */
    suspend fun cambiarEstilo(usuarioId: String, estilo: EstiloAvatar) =
        usuarioDao.actualizarEstiloAvatar(usuarioId, estilo)

    private suspend fun descargar(semilla: String, estilo: String): ByteArray? = try {
        api.avatar(estilo = estilo, semilla = semilla).use { it.bytes() }
    } catch (_: IOException) {
        null // sin internet o se acabó el tiempo de espera
    } catch (_: HttpException) {
        null // el servidor respondió con un error
    }
}
