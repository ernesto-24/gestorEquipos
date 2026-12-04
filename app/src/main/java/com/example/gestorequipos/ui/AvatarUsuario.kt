package com.example.gestorequipos.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

private val SinAvatar: StateFlow<ByteArray?> = MutableStateFlow(null)

/**
 * De dónde sale el PNG de cada usuario. `AppNavegacion` lo conecta con el `AvatarViewModel`;
 * por defecto (por ejemplo en las `@Preview`) nunca hay imagen y se dibujan las iniciales.
 */
val LocalAvatarDe = compositionLocalOf<(Usuario) -> StateFlow<ByteArray?>> { { SinAvatar } }

private val ColoresAvatar = listOf(
    Color(0xFF1565C0),
    Color(0xFF2E7D32),
    Color(0xFFE65100),
    Color(0xFF6A1B9A),
    Color(0xFFC62828),
    Color(0xFF00838F),
    Color(0xFF4E342E),
    Color(0xFF283593)
)

/** Avatar circular del usuario; mientras carga, o si no hay imagen, muestra sus iniciales. */
@Composable
fun AvatarUsuario(usuario: Usuario, tamano: Dp, modifier: Modifier = Modifier) {
    val avatarDe = LocalAvatarDe.current
    val flujo = remember(avatarDe, usuario.id, usuario.estiloAvatar) { avatarDe(usuario) }
    val imagen by flujo.collectAsStateWithLifecycle()
    AvatarConImagen(imagen = imagen, usuario = usuario, tamano = tamano, modifier = modifier)
}

/** Dibuja [imagen] en un círculo, o las iniciales de [usuario] si todavía no hay imagen. */
@Composable
fun AvatarConImagen(imagen: ByteArray?, usuario: Usuario, tamano: Dp, modifier: Modifier = Modifier) {
    val bitmap by produceState<ImageBitmap?>(null, imagen) {
        value = if (imagen == null) {
            null
        } else {
            withContext(Dispatchers.Default) {
                BitmapFactory.decodeByteArray(imagen, 0, imagen.size)?.asImageBitmap()
            }
        }
    }
    val descripcion = "Avatar de ${usuario.nombre}"
    val imagenDecodificada = bitmap

    if (imagenDecodificada != null) {
        Image(
            bitmap = imagenDecodificada,
            contentDescription = descripcion,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(tamano)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(tamano)
                .clip(CircleShape)
                .background(colorDelUsuario(usuario.id))
                .semantics { contentDescription = descripcion }
        ) {
            Text(
                text = iniciales(usuario.nombre),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (tamano.value * 0.4f).sp
            )
        }
    }
}

/** Primera letra de las dos primeras palabras ("Ernesto Berthon" → "EB"); con una palabra, sus dos primeras letras. */
internal fun iniciales(nombre: String): String {
    val palabras = nombre.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        palabras.isEmpty() -> "?"
        palabras.size == 1 -> palabras[0].take(2).uppercase()
        else -> "${palabras[0].first()}${palabras[1].first()}".uppercase()
    }
}

/** Siempre el mismo color para el mismo id, así el avatar no cambia entre pantallas ni entre sesiones. */
internal fun colorDelUsuario(usuarioId: String): Color =
    ColoresAvatar[(usuarioId.hashCode() and Int.MAX_VALUE) % ColoresAvatar.size]
