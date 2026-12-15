package com.example.gestorequipos.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.Usuario
import java.time.format.DateTimeFormatter

val formatoFecha: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
val formatoFechaHora: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

// Colores de estado. Todos tienen buen contraste con texto blanco, en tema claro y oscuro.
val ColorVerde = Color(0xFF2E7D32)
val ColorRojo = Color(0xFFC62828)
val ColorNaranja = Color(0xFFC45500)
val ColorAzul = Color(0xFF1565C0)
val ColorGris = Color(0xFF616161)

/** Medidas compartidas por todas las pantallas, para que el espaciado sea el mismo en toda la app. */
object Espaciado {
    /** Margen de cada pantalla y relleno interno de las tarjetas. */
    val pantalla = 16.dp

    /** Separación entre tarjetas o bloques de una lista. */
    val entreElementos = 12.dp

    /** Separación entre líneas de texto o iconos dentro de una tarjeta. */
    val pequeno = 8.dp
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    titulo: String,
    onVolver: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = { Text(titulo, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            if (onVolver != null) {
                IconButton(onClick = onVolver) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            }
        },
        actions = acciones,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

/** Botón de texto con los colores de la [BarraSuperior] (el de texto normal usa el color primario y no se vería). */
@Composable
fun BotonDeBarra(texto: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Text(texto)
    }
}

/** Tarjeta con elevación y esquinas iguales en toda la app. Con [onClick] es pulsable. */
@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    colores: CardColors = CardDefaults.cardColors(containerColor = colorDeTarjeta()),
    borde: BorderStroke? = null,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val elevacion = CardDefaults.cardElevation(defaultElevation = 2.dp)
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            colors = colores,
            elevation = elevacion,
            border = borde,
            content = contenido
        )
    } else {
        Card(
            modifier = modifier,
            colors = colores,
            elevation = elevacion,
            border = borde,
            content = contenido
        )
    }
}

/** Blanco sobre el fondo claro; un gris un poco más claro que el fondo en el tema oscuro. */
@Composable
fun colorDeTarjeta(): Color {
    val esquema = MaterialTheme.colorScheme
    return if (esquema.background.luminance() > 0.5f) esquema.surfaceContainerLowest else esquema.surfaceContainer
}

@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    )
}

@Composable
fun Etiqueta(texto: String, color: Color) {
    Surface(color = color, shape = RoundedCornerShape(50)) {
        Text(
            text = texto,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ChipEstadoTarea(estado: EstadoTarea) {
    when (estado) {
        EstadoTarea.PENDIENTE -> Etiqueta("Pendiente", ColorGris)
        EstadoTarea.EN_PROGRESO -> Etiqueta("En progreso", ColorAzul)
        EstadoTarea.EN_REVISION -> Etiqueta("En revisión", ColorNaranja)
        EstadoTarea.HECHA -> Etiqueta("Hecha", ColorVerde)
    }
}

@Composable
fun CampoDeTexto(
    etiqueta: String,
    valor: String,
    onCambiar: (String) -> Unit,
    esContrasena: Boolean = false,
    icono: ImageVector? = null,
    teclado: KeyboardType = if (esContrasena) KeyboardType.Password else KeyboardType.Text,
    lineas: Int = 1
) {
    val iconoInicial: (@Composable () -> Unit)? = if (icono != null) {
        { Icon(icono, contentDescription = null) }
    } else {
        null
    }
    var mostrarContrasena by rememberSaveable { mutableStateOf(false) }
    val botonMostrar: (@Composable () -> Unit)? = if (esContrasena) {
        {
            TextButton(onClick = { mostrarContrasena = !mostrarContrasena }) {
                Text(if (mostrarContrasena) "Ocultar" else "Mostrar")
            }
        }
    } else {
        null
    }
    OutlinedTextField(
        value = valor,
        onValueChange = onCambiar,
        label = { Text(etiqueta) },
        leadingIcon = iconoInicial,
        trailingIcon = botonMostrar,
        singleLine = lineas <= 1,
        minLines = lineas.coerceAtLeast(1),
        maxLines = if (lineas <= 1) 1 else lineas + 3,
        visualTransformation = if (esContrasena && !mostrarContrasena) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Círculo de carga centrado, mientras Room todavía no devuelve los datos. */
@Composable
fun Cargando(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

/** Mensaje para listas o pantallas sin contenido: un icono dentro de un círculo, un título y, si hace falta, una ayuda. */
@Composable
fun EstadoVacio(
    icono: ImageVector,
    titulo: String,
    modifier: Modifier = Modifier,
    mensaje: String? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Espaciado.pantalla, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Espaciado.pequeno)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(36.dp)
            )
        }
        Text(titulo, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (mensaje != null) {
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Tarjeta roja con un icono de aviso; se usa para errores dentro de un formulario o un diálogo. */
@Composable
fun TarjetaError(mensaje: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

/**
 * Muestra [error] en un `Snackbar` y llama a [onLimpiar] cuando se cierra.
 * [accion] agrega un botón al aviso (por ejemplo, "Ver Premium").
 * Con [habilitado] en false no se muestra (por ejemplo, si hay un diálogo abierto que ya lo enseña).
 */
@Composable
fun AvisoDeError(
    error: String?,
    snackbarHostState: SnackbarHostState,
    onLimpiar: () -> Unit,
    habilitado: Boolean = true,
    accion: Pair<String, () -> Unit>? = null
) {
    val accionActual by rememberUpdatedState(accion)
    val limpiarActual by rememberUpdatedState(onLimpiar)
    LaunchedEffect(error, habilitado) {
        if (error != null && habilitado) {
            val resultado = snackbarHostState.showSnackbar(
                message = error,
                actionLabel = accionActual?.first,
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            if (resultado == SnackbarResult.ActionPerformed) {
                accionActual?.second?.invoke()
            }
            limpiarActual()
        }
    }
}

/**
 * Diálogo con un formulario. Si [error] no es null se muestra dentro del diálogo
 * (un `Snackbar` quedaría tapado por él); [accionError] agrega un botón bajo el error.
 */
@Composable
fun DialogoSimple(
    titulo: String,
    textoConfirmar: String,
    onCerrar: () -> Unit,
    onConfirmar: () -> Unit = onCerrar,
    error: String? = null,
    accionError: Pair<String, () -> Unit>? = null,
    contenido: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)
            ) {
                contenido()
                if (error != null) {
                    TarjetaError(error)
                    if (accionError != null) {
                        TextButton(onClick = accionError.second) { Text(accionError.first) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirmar) { Text(textoConfirmar) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    )
}

@Composable
fun MenuDeMiembros(
    textoBoton: String,
    miembros: List<Usuario>,
    onElegir: (Usuario) -> Unit
) {
    var menuAbierto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { menuAbierto = true }) {
            Text(textoBoton, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
            miembros.forEach { miembro ->
                DropdownMenuItem(
                    text = { Text(miembro.nombre) },
                    leadingIcon = { AvatarUsuario(miembro, tamano = 28.dp) },
                    onClick = {
                        onElegir(miembro)
                        menuAbierto = false
                    }
                )
            }
        }
    }
}

/** Logo de la app: un cuadrado redondeado con degradado y una marca de "hecho". */
@Composable
fun LogoApp(tamano: Dp, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(tamano)
            .clip(RoundedCornerShape(tamano * 0.28f))
            .background(
                Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                )
            )
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(tamano * 0.55f)
        )
    }
}
