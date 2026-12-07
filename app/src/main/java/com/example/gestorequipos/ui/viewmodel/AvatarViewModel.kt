package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.AvatarRepositorio
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/** Estado de la pantalla "Elegir avatar": solo las vistas previas de los estilos. */
data class AvatarUiState(
    /** Usuario al que pertenecen las vistas previas (la semilla es su correo). */
    val usuarioId: String? = null,
    /** Vistas previas ya descargadas; si un estilo no está, no hubo imagen (cargando o sin internet). */
    val previsualizaciones: Map<EstiloAvatar, ByteArray> = emptyMap(),
    /** Estilos que se están descargando ahora mismo. */
    val cargando: Set<EstiloAvatar> = emptySet(),
    val guardando: Boolean = false
)

/**
 * Avatares en la interfaz. Se comparte entre pantallas (un solo ViewModel para toda la app),
 * así un mismo avatar se pide una vez y se reutiliza en todas las listas.
 */
class AvatarViewModel(
    private val avatarRepositorio: AvatarRepositorio,
    private val sesionRepositorio: SesionRepositorio
) : ViewModel() {

    // Un flujo por usuario y estilo: si el usuario cambia de estilo, se pide el nuevo.
    private val avatares = ConcurrentHashMap<String, MutableStateFlow<ByteArray?>>()

    private val _estado = MutableStateFlow(AvatarUiState())
    val estado: StateFlow<AvatarUiState> = _estado.asStateFlow()

    /**
     * PNG del avatar del usuario, o null mientras carga o si no hay imagen (sin internet y sin caché).
     * Se puede llamar desde cualquier recomposición: la descarga solo se lanza la primera vez.
     */
    fun avatarDe(usuario: Usuario): StateFlow<ByteArray?> {
        val clave = "${usuario.id}:${usuario.estiloAvatar.valorApi}"
        return avatares.getOrPut(clave) {
            MutableStateFlow<ByteArray?>(null).also { flujo ->
                viewModelScope.launch { flujo.value = avatarRepositorio.obtener(usuario) }
            }
        }
    }

    /** Descarga la vista previa de [estilo] para el usuario actual (sin guardarla en Room). */
    fun previsualizar(estilo: EstiloAvatar) {
        viewModelScope.launch {
            val usuario = sesionRepositorio.usuarioActual.first() ?: return@launch
            // Si entró otro usuario, las vistas previas del anterior ya no sirven.
            val actual = _estado.value.takeIf { it.usuarioId == usuario.id } ?: AvatarUiState(usuarioId = usuario.id)
            if (estilo in actual.previsualizaciones || estilo in actual.cargando) {
                _estado.value = actual
                return@launch
            }
            _estado.value = actual.copy(cargando = actual.cargando + estilo)

            val imagen = avatarRepositorio.previsualizar(usuario.correo, estilo)
            _estado.update { estado ->
                if (estado.usuarioId != usuario.id) {
                    estado
                } else {
                    estado.copy(
                        cargando = estado.cargando - estilo,
                        previsualizaciones = if (imagen != null) estado.previsualizaciones + (estilo to imagen) else estado.previsualizaciones
                    )
                }
            }
        }
    }

    /** Guarda el estilo elegido y avisa con [alTerminar]; el avatar nuevo se descarga al mostrarse. */
    fun guardarEstilo(estilo: EstiloAvatar, alTerminar: () -> Unit) {
        viewModelScope.launch {
            val usuario = sesionRepositorio.usuarioActual.first() ?: return@launch
            if (estilo != usuario.estiloAvatar) {
                _estado.update { it.copy(guardando = true) }
                // La vista previa ya descargada se guarda en el historial, así no hace falta bajarla otra vez.
                val vistaPrevia = _estado.value.takeIf { it.usuarioId == usuario.id }?.previsualizaciones?.get(estilo)
                avatarRepositorio.cambiarEstilo(usuario.id, estilo, imagen = vistaPrevia)
                _estado.update { it.copy(guardando = false) }
            }
            alTerminar()
        }
    }
}
