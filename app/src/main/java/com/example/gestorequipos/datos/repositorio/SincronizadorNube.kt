package com.example.gestorequipos.datos.repositorio

import android.util.Log
import com.example.gestorequipos.datos.local.dao.SincronizacionDao
import com.example.gestorequipos.datos.remoto.BaseDatosNube
import com.example.gestorequipos.datos.remoto.FilaFoto
import com.example.gestorequipos.datos.remoto.FotoNube
import com.example.gestorequipos.datos.remoto.nullSiFallaLaRed
import com.google.gson.Gson
import com.google.gson.JsonParseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Mantiene Room igual que la nube. Mientras alguna pantalla observa datos de proyectos, pide a la
 * nube cada [intervalo] los proyectos del usuario y, si algo cambió, los copia en Room;
 * las pantallas leen Room y se actualizan solas. Así se ven los cambios de los demás miembros.
 */
class SincronizadorNube(
    private val nube: BaseDatosNube,
    private val dao: SincronizacionDao,
    /** Uid del usuario con la sesión abierta, o null. */
    private val idUsuario: () -> String?,
    alcance: CoroutineScope,
    private val intervalo: Long = 5_000,
    private val gson: Gson = Gson()
) {
    private val candado = Mutex()

    /** Última foto copiada en Room y de qué usuario era (para no reescribir Room si nada cambió). */
    private var ultima: Pair<String, FotoNube>? = null

    private val _sinConexion = MutableStateFlow(false)

    /** true si la última vez no se pudo hablar con la nube: lo que se ve es lo último guardado. */
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    /** Copia ahora en Room lo que hay en la nube. Devuelve false si no hubo conexión. */
    suspend fun sincronizar(): Boolean = candado.withLock {
        val id = idUsuario() ?: return@withLock false
        val foto = nullSiFallaLaRed { descargar(id) }
        _sinConexion.value = foto == null
        if (foto == null) return@withLock false
        if (ultima != id to foto) {
            if (!copiarEnRoom(foto)) return@withLock true
            ultima = id to foto
        }
        true
    }

    /**
     * Reemplaza Room con [foto]. Si algo falla (datos raros editados a mano en la nube), no cierra
     * la app: Room se queda como estaba y se reintenta en la próxima vuelta.
     */
    private suspend fun copiarEnRoom(foto: FotoNube): Boolean = try {
        dao.reemplazar(foto.aCopiaLocal())
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("SincronizadorNube", "No se pudo copiar la nube en Room", e)
        false
    }

    private suspend fun descargar(usuarioId: String): FotoNube? {
        val fila = nube.consultar<FilaFoto>(FotoNube.CONSULTA, usuarioId).firstOrNull() ?: return null
        return try {
            gson.fromJson(fila.datos, FotoNube::class.java)
        } catch (e: JsonParseException) {
            Log.e("SincronizadorNube", "La foto de la nube no se pudo leer", e)
            null
        }
    }

    // Un solo ciclo de sincronización para toda la app, activo solo mientras alguien lo escucha.
    private val latido: Flow<Unit> = flow<Unit> {
        while (true) {
            sincronizar()
            delay(intervalo)
        }
    }.shareIn(alcance, SharingStarted.WhileSubscribed())

    /** Devuelve [flujo] tal cual y, mientras se observe, mantiene Room sincronizado con la nube. */
    fun <T> mientrasSeObserva(flujo: Flow<T>): Flow<T> = channelFlow {
        launch { latido.collect {} }
        flujo.collect { send(it) }
    }
}
