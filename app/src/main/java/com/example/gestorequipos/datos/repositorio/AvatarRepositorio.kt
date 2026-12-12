package com.example.gestorequipos.datos.repositorio

import com.example.gestorequipos.datos.local.dao.AvatarDao
import com.example.gestorequipos.datos.local.dao.UsuarioDao
import com.example.gestorequipos.datos.local.entidades.AvatarEntity
import com.example.gestorequipos.datos.remoto.DiceBearApi
import com.example.gestorequipos.datos.remoto.nullSiFallaLaRed
import com.example.gestorequipos.modelo.EntradaHistorialAvatar
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Avatares de DiceBear con Room como caché:
 *  1. Si en Room hay una imagen con el mismo estilo que tiene el usuario, se usa sin internet.
 *  2. Si no hay, o el usuario cambió de estilo, se descarga (seed = correo) y se guarda en Room.
 *  3. Si la descarga falla, se devuelve la imagen vieja de Room, o null si nunca se descargó.
 *
 * El historial de estilos de cada usuario está en la nube ([HistorialAvatarRepositorio]).
 */
class AvatarRepositorio(
    private val avatarDao: AvatarDao,
    private val usuarioDao: UsuarioDao,
    private val api: DiceBearApi,
    private val historialRepositorio: HistorialAvatarRepositorio,
    private val ahora: () -> Long = System::currentTimeMillis,
    /** Guarda el estilo nuevo en el usuario de la nube, para que los demás vean tu avatar. */
    private val guardarEstiloEnNube: suspend (usuarioId: String, estilo: EstiloAvatar) -> Unit = { _, _ -> }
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

    // Imágenes de estilos viejos del historial, solo en memoria (se pueden volver a pedir a DiceBear).
    private val imagenesHistorial = ConcurrentHashMap<String, ByteArray>()

    // Solo una operación del historial a la vez, para no anotar el mismo estilo dos veces.
    private val candadoHistorial = Mutex()

    /**
     * Cambia el estilo del usuario y lo anota en el historial de la nube. [imagen] es la vista
     * previa ya descargada, para no pedirla otra vez al mostrar el historial.
     * La próxima vez que se pida su avatar se descargará el nuevo.
     */
    suspend fun cambiarEstilo(usuario: Usuario, estilo: EstiloAvatar, imagen: ByteArray? = null) {
        if (imagen != null) imagenesHistorial[claveImagen(usuario.correo, estilo)] = imagen
        // Primero la nube y después Room: al cambiar Room, el perfil se recarga y ya encuentra
        // el estilo nuevo anotado, así no lo anota otra vez. El candado evita que se crucen.
        candadoHistorial.withLock {
            historialRepositorio.agregar(usuario.correo, estilo)
            nullSiFallaLaRed { guardarEstiloEnNube(usuario.id, estilo) }
            usuarioDao.actualizarEstiloAvatar(usuario.id, estilo)
        }
    }

    /**
     * Avatares que tuvo el usuario, del más nuevo (el actual) al más viejo, con su imagen.
     * Devuelve null si no se pudo leer la nube (sin internet).
     *
     * Si el estilo actual no es el último de la nube (primera vez, o se cambió sin internet),
     * se anota ahora.
     */
    suspend fun historial(usuario: Usuario): List<EntradaHistorialAvatar>? {
        val registros = candadoHistorial.withLock {
            val leidos = historialRepositorio.obtener(usuario.correo) ?: return null
            if (leidos.firstOrNull()?.estilo != usuario.estiloAvatar &&
                historialRepositorio.agregar(usuario.correo, usuario.estiloAvatar)
            ) {
                historialRepositorio.obtener(usuario.correo) ?: return null
            } else {
                leidos
            }
        }
        return registros.map { registro ->
            EntradaHistorialAvatar(
                id = registro.id,
                estilo = registro.estilo,
                imagen = imagenDe(usuario, registro.estilo),
                desde = registro.desde
            )
        }
    }

    private suspend fun imagenDe(usuario: Usuario, estilo: EstiloAvatar): ByteArray? {
        if (estilo == usuario.estiloAvatar) return obtener(usuario) // está en la caché de Room
        val clave = claveImagen(usuario.correo, estilo)
        imagenesHistorial[clave]?.let { return it }
        return descargar(usuario.correo, estilo.valorApi)?.also { imagenesHistorial[clave] = it }
    }

    private fun claveImagen(correo: String, estilo: EstiloAvatar) = "$correo:${estilo.valorApi}"

    private suspend fun descargar(semilla: String, estilo: String): ByteArray? = try {
        api.avatar(estilo = estilo, semilla = semilla).use { it.bytes() }
    } catch (_: IOException) {
        null // sin internet o se acabó el tiempo de espera
    } catch (_: HttpException) {
        null // el servidor respondió con un error
    }
}
