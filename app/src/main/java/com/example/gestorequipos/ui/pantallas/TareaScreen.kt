package com.example.gestorequipos.ui.pantallas

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.modelo.Adjunto
import com.example.gestorequipos.modelo.AdjuntoNuevo
import com.example.gestorequipos.modelo.Entrega
import com.example.gestorequipos.modelo.NivelPeso
import com.example.gestorequipos.modelo.PlantillaPesos
import com.example.gestorequipos.modelo.ReglasAdjuntos
import com.example.gestorequipos.modelo.Tarea
import com.example.gestorequipos.modelo.TipoAdjunto
import com.example.gestorequipos.modelo.Usuario
import com.example.gestorequipos.ui.AvatarUsuario
import com.example.gestorequipos.ui.AvisoDeError
import com.example.gestorequipos.ui.BarraSuperior
import com.example.gestorequipos.ui.CampoDeTexto
import com.example.gestorequipos.ui.Cargando
import com.example.gestorequipos.ui.ChipEstadoTarea
import com.example.gestorequipos.ui.ColorGris
import com.example.gestorequipos.ui.ColorNaranja
import com.example.gestorequipos.ui.ColorVerde
import com.example.gestorequipos.ui.DialogoSimple
import com.example.gestorequipos.ui.Espaciado
import com.example.gestorequipos.ui.EstadoVacio
import com.example.gestorequipos.ui.Etiqueta
import com.example.gestorequipos.ui.MenuDeMiembros
import com.example.gestorequipos.ui.Tarjeta
import com.example.gestorequipos.ui.TituloSeccion
import com.example.gestorequipos.ui.VistaPreviaClaroOscuro
import com.example.gestorequipos.ui.formatoFecha
import com.example.gestorequipos.ui.formatoFechaHora
import com.example.gestorequipos.ui.theme.GestorEquiposTheme
import com.example.gestorequipos.ui.viewmodel.TareaUiState

@Composable
fun TareaScreen(
    estado: TareaUiState,
    onVolver: () -> Unit,
    onAsignar: (usuarioId: String) -> Unit,
    onVotar: (nivelId: String) -> Unit,
    onEntregar: (mensaje: String, alTerminar: () -> Unit) -> Unit,
    onRevisar: (entregaId: String, aprobada: Boolean) -> Unit,
    onLimpiarError: () -> Unit,
    onAbrirArchivo: (Adjunto) -> Unit = {},
    onArchivoAbierto: () -> Unit = {},
    onAgregarArchivo: (Uri) -> Unit = {},
    onAgregarEnlace: (texto: String) -> Boolean = { true },
    onAgregarNota: (texto: String) -> Boolean = { true },
    onQuitarAdjunto: (indice: Int) -> Unit = {},
    onDescartarBorrador: () -> Unit = {},
    onMostrarError: (mensaje: String) -> Unit = {}
) {
    val tarea = estado.tarea
    val miembros = estado.proyecto?.miembros.orEmpty()
    val plantilla = estado.proyecto?.plantilla
    var mostrarDialogoEntrega by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val contexto = LocalContext.current

    // Abre con otra app el archivo que se acaba de descargar.
    val paraAbrir = estado.adjuntos.paraAbrir
    LaunchedEffect(paraAbrir) {
        if (paraAbrir == null) return@LaunchedEffect
        val ver = Intent(Intent.ACTION_VIEW)
            .setDataAndType(paraAbrir.uri, paraAbrir.tipoMime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            contexto.startActivity(Intent.createChooser(ver, "Abrir con"))
        } catch (_: ActivityNotFoundException) {
            onMostrarError("No hay ninguna app para abrir este tipo de archivo")
        }
        onArchivoAbierto()
    }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Tarea", onVolver = onVolver) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { espacioInterno ->
        if (estado.cargando) {
            Cargando(Modifier.padding(espacioInterno))
            return@Scaffold
        }
        if (tarea == null) {
            EstadoVacio(
                icono = Icons.Default.Warning,
                titulo = "Esta tarea ya no existe",
                modifier = Modifier.padding(espacioInterno)
            )
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterno),
            contentPadding = PaddingValues(Espaciado.pantalla),
            verticalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)
        ) {
            item {
                TarjetaDatosTarea(
                    tarea = tarea,
                    miembros = miembros,
                    puedeAsignar = estado.puedeAsignar,
                    coordinador = estado.ciclo?.coordinador,
                    onAsignar = onAsignar
                )
            }
            if (plantilla != null) {
                item {
                    SeccionVotacion(
                        plantilla = plantilla,
                        cantidadVotos = tarea.cantidadVotos,
                        totalMiembros = miembros.size,
                        pesoResultante = tarea.peso,
                        onVotar = onVotar
                    )
                }
            }
            item { TituloSeccion("Entregas") }
            if (tarea.entregas.isEmpty()) {
                item {
                    EstadoVacio(
                        icono = Icons.Default.Info,
                        titulo = "Todavía no hay entregas",
                        mensaje = "Cuando alguien entregue su trabajo aparecerá aquí."
                    )
                }
            }
            items(tarea.entregas, key = { it.id }) { entrega ->
                TarjetaEntrega(
                    entrega = entrega,
                    descargandoId = estado.adjuntos.descargandoId,
                    onRevisar = { aprobada -> onRevisar(entrega.id, aprobada) },
                    onAbrirArchivo = onAbrirArchivo,
                    onError = onMostrarError
                )
            }
            item {
                Button(onClick = { mostrarDialogoEntrega = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Nueva entrega")
                }
            }
        }
    }

    if (mostrarDialogoEntrega) {
        DialogoNuevaEntrega(
            error = estado.error,
            nuevos = estado.adjuntos.nuevos,
            leyendoArchivo = estado.adjuntos.leyendoArchivo,
            onAgregarArchivo = onAgregarArchivo,
            onAgregarEnlace = onAgregarEnlace,
            onAgregarNota = onAgregarNota,
            onQuitarAdjunto = onQuitarAdjunto,
            onEntregar = { mensaje -> onEntregar(mensaje) { mostrarDialogoEntrega = false } },
            onCerrar = {
                mostrarDialogoEntrega = false
                onDescartarBorrador()
                onLimpiarError()
            }
        )
    }

    // Con el diálogo abierto el error se ve dentro de él; si no, en un Snackbar.
    AvisoDeError(
        error = estado.error,
        snackbarHostState = snackbarHostState,
        onLimpiar = onLimpiarError,
        habilitado = !mostrarDialogoEntrega
    )
}

/**
 * Datos de la tarea. Solo el coordinador del ciclo ([puedeAsignar]) ve el menú para elegir responsable;
 * a los demás, si la tarea no tiene responsable, se les dice quién la asigna.
 */
@Composable
private fun TarjetaDatosTarea(
    tarea: Tarea,
    miembros: List<Usuario>,
    puedeAsignar: Boolean,
    coordinador: Usuario?,
    onAsignar: (String) -> Unit
) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Espaciado.pantalla), verticalArrangement = Arrangement.spacedBy(Espaciado.pequeno)) {
            Text(tarea.titulo, style = MaterialTheme.typography.titleLarge)
            if (tarea.descripcion.isNotBlank()) {
                Text(tarea.descripcion, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                text = "Fecha límite: ${tarea.fechaLimite.format(formatoFecha)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Estado: ", style = MaterialTheme.typography.bodyMedium)
                ChipEstadoTarea(tarea.estado)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (tarea.responsable != null) {
                    AvatarUsuario(tarea.responsable, tamano = 32.dp)
                }
                Text(
                    text = "Responsable: ${tarea.responsable?.nombre ?: "Sin asignar"}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = if (tarea.responsable != null) Espaciado.pequeno else 0.dp)
                )
                if (puedeAsignar) {
                    MenuDeMiembros(
                        textoBoton = if (tarea.responsable == null) "Asignar" else "Cambiar responsable",
                        miembros = miembros,
                        onElegir = { onAsignar(it.id) }
                    )
                }
            }
            if (!puedeAsignar && tarea.responsable == null && coordinador != null) {
                Text(
                    "La asigna el coordinador del ciclo (${coordinador.nombre}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SeccionVotacion(
    plantilla: PlantillaPesos,
    cantidadVotos: Int,
    totalMiembros: Int,
    pesoResultante: NivelPeso?,
    onVotar: (String) -> Unit
) {
    var nivelElegido by remember { mutableStateOf<NivelPeso?>(null) }

    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Espaciado.pantalla), verticalArrangement = Arrangement.spacedBy(Espaciado.pequeno)) {
            TituloSeccion("Votación de peso")
            Text(
                plantilla.nombre,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                plantilla.niveles.forEach { nivel ->
                    FilterChip(
                        selected = nivel == nivelElegido,
                        onClick = { nivelElegido = nivel },
                        label = { Text("${nivel.etiqueta} (${nivel.valor})") }
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    nivelElegido?.let { onVotar(it.id) }
                    nivelElegido = null
                },
                enabled = nivelElegido != null
            ) {
                Text("Votar")
            }
            Text("Han votado $cantidadVotos de $totalMiembros")
            if (pesoResultante != null) {
                Text(
                    text = "Peso resultante: ${pesoResultante.etiqueta} (${pesoResultante.valor})",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TarjetaEntrega(
    entrega: Entrega,
    descargandoId: String?,
    onRevisar: (aprobada: Boolean) -> Unit,
    onAbrirArchivo: (Adjunto) -> Unit,
    onError: (String) -> Unit
) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Espaciado.pantalla), verticalArrangement = Arrangement.spacedBy(Espaciado.pequeno)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarUsuario(entrega.autor, tamano = 32.dp)
                Text(
                    text = entrega.autor.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                EtiquetaEstadoEntrega(entrega.aprobada)
            }
            Text(
                text = entrega.fecha.format(formatoFechaHora),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (entrega.mensaje.isNotBlank()) {
                Text(entrega.mensaje)
            }
            entrega.adjuntos.forEach { adjunto ->
                FilaAdjunto(
                    adjunto = adjunto,
                    descargando = adjunto.archivoId != null && adjunto.archivoId == descargandoId,
                    onAbrirArchivo = { onAbrirArchivo(adjunto) },
                    onError = onError
                )
            }
            if (entrega.revisor != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarUsuario(entrega.revisor, tamano = 24.dp)
                    Text(
                        text = "Revisó: ${entrega.revisor.nombre}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            if (entrega.aprobada == null) {
                BotonesDeRevision(onRevisar)
            }
        }
    }
}

@Composable
private fun EtiquetaEstadoEntrega(aprobada: Boolean?) {
    when (aprobada) {
        null -> Etiqueta("Pendiente", ColorGris)
        true -> Etiqueta("Aprobada", ColorVerde)
        false -> Etiqueta("Cambios pedidos", ColorNaranja)
    }
}

/**
 * Un adjunto de una entrega: los archivos se descargan y abren al tocarlos, los enlaces se abren en
 * el navegador y las notas se muestran tal cual.
 */
@Composable
private fun FilaAdjunto(
    adjunto: Adjunto,
    descargando: Boolean,
    onAbrirArchivo: () -> Unit,
    onError: (String) -> Unit
) {
    val manejadorDeEnlaces = LocalUriHandler.current
    val icono = @Composable {
        Icon(iconoDeAdjunto(adjunto.tipo), contentDescription = textoDeTipoAdjunto(adjunto.tipo))
    }
    when (adjunto.tipo) {
        TipoAdjunto.ARCHIVO -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(enabled = !descargando, onClick = onAbrirArchivo),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icono()
            Text(
                adjunto.contenido,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
            if (descargando) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        TipoAdjunto.ENLACE -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable {
                    try {
                        manejadorDeEnlaces.openUri(adjunto.contenido)
                    } catch (_: Exception) {
                        // Sin navegador, openUri lanza ActivityNotFoundException o IllegalArgumentException.
                        onError("No hay ninguna app para abrir enlaces")
                    }
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            icono()
            Text(
                adjunto.contenido,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        TipoAdjunto.NOTA -> Row(verticalAlignment = Alignment.CenterVertically) {
            icono()
            Text(adjunto.contenido, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

private fun iconoDeAdjunto(tipo: TipoAdjunto): ImageVector {
    return when (tipo) {
        TipoAdjunto.ARCHIVO -> Icons.Default.Info
        TipoAdjunto.ENLACE -> Icons.Default.Share
        TipoAdjunto.NOTA -> Icons.Default.Edit
    }
}

private fun textoDeTipoAdjunto(tipo: TipoAdjunto): String {
    return when (tipo) {
        TipoAdjunto.ARCHIVO -> "Archivo"
        TipoAdjunto.ENLACE -> "Enlace"
        TipoAdjunto.NOTA -> "Nota"
    }
}

@Composable
private fun BotonesDeRevision(onRevisar: (aprobada: Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { onRevisar(true) }) { Text("Aprobar") }
        OutlinedButton(onClick = { onRevisar(false) }) { Text("Pedir cambios") }
    }
}

/** Qué campo de texto muestra el diálogo de entrega para agregar un adjunto. */
private enum class CampoAdjunto { NINGUNO, ENLACE, NOTA }

/**
 * Arma una entrega: mensaje y varios adjuntos (archivos del teléfono, enlaces y notas). Lo agregado
 * vive en el ViewModel ([nuevos]) para no perderlo al girar la pantalla.
 */
@Composable
private fun DialogoNuevaEntrega(
    error: String?,
    nuevos: List<AdjuntoNuevo>,
    leyendoArchivo: Boolean,
    onAgregarArchivo: (Uri) -> Unit,
    onAgregarEnlace: (String) -> Boolean,
    onAgregarNota: (String) -> Boolean,
    onQuitarAdjunto: (indice: Int) -> Unit,
    onEntregar: (mensaje: String) -> Unit,
    onCerrar: () -> Unit
) {
    var mensaje by rememberSaveable { mutableStateOf("") }
    var campo by rememberSaveable { mutableStateOf(CampoAdjunto.NINGUNO) }
    var texto by rememberSaveable { mutableStateOf("") }
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onAgregarArchivo(uri)
    }

    DialogoSimple(
        titulo = "Nueva entrega",
        textoConfirmar = "Enviar",
        onCerrar = onCerrar,
        onConfirmar = { onEntregar(mensaje) },
        error = error
    ) {
        CampoDeTexto("Mensaje", mensaje, onCambiar = { mensaje = it })
        if (nuevos.isNotEmpty()) {
            Text("Adjuntos", style = MaterialTheme.typography.labelLarge)
            nuevos.forEachIndexed { indice, adjunto ->
                FilaAdjuntoNuevo(adjunto, onQuitar = { onQuitarAdjunto(indice) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { selector.launch(arrayOf("*/*")) },
                enabled = !leyendoArchivo,
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                if (leyendoArchivo) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Archivo")
                }
            }
            OutlinedButton(
                onClick = { campo = if (campo == CampoAdjunto.ENLACE) CampoAdjunto.NINGUNO else CampoAdjunto.ENLACE },
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) { Text("Enlace") }
            OutlinedButton(
                onClick = { campo = if (campo == CampoAdjunto.NOTA) CampoAdjunto.NINGUNO else CampoAdjunto.NOTA },
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) { Text("Nota") }
        }
        if (campo != CampoAdjunto.NINGUNO) {
            val esEnlace = campo == CampoAdjunto.ENLACE
            CampoDeTexto(
                etiqueta = if (esEnlace) "Enlace (por ejemplo github.com/equipo)" else "Nota",
                valor = texto,
                onCambiar = { texto = it },
                teclado = if (esEnlace) KeyboardType.Uri else KeyboardType.Text
            )
            TextButton(onClick = {
                val agregado = if (esEnlace) onAgregarEnlace(texto) else onAgregarNota(texto)
                if (agregado) {
                    texto = ""
                    campo = CampoAdjunto.NINGUNO
                }
            }) { Text("Agregar") }
        }
        Text(
            "Archivos de cualquier tipo, hasta 5 MB en total",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Un adjunto del borrador, con una ✕ para quitarlo. */
@Composable
private fun FilaAdjuntoNuevo(adjunto: AdjuntoNuevo, onQuitar: () -> Unit) {
    val (tipo, descripcion) = when (adjunto) {
        is AdjuntoNuevo.Archivo ->
            TipoAdjunto.ARCHIVO to "${adjunto.nombre} (${ReglasAdjuntos.formatoTamano(adjunto.tamano.toLong())})"
        is AdjuntoNuevo.Enlace -> TipoAdjunto.ENLACE to adjunto.url
        is AdjuntoNuevo.Nota -> TipoAdjunto.NOTA to adjunto.texto.split(Regex("\\s+")).take(6).joinToString(" ")
            .let { if (it.length < adjunto.texto.trim().length) "$it…" else it }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(iconoDeAdjunto(tipo), contentDescription = textoDeTipoAdjunto(tipo))
        Text(
            descripcion,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        )
        IconButton(onClick = onQuitar, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Quitar")
        }
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaTareaScreen() {
    GestorEquiposTheme {
        TareaScreen(
            estado = TareaUiState(
                tarea = DatosEjemplo.tareaConfigurarRepositorio,
                proyecto = DatosEjemplo.proyectoReciclaje,
                usuario = DatosEjemplo.usuarioActual,
                cargando = false
            ),
            onVolver = {},
            onAsignar = {},
            onVotar = {},
            onEntregar = { _, _ -> },
            onRevisar = { _, _ -> },
            onLimpiarError = {}
        )
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaDialogoNuevaEntrega() {
    GestorEquiposTheme {
        DialogoNuevaEntrega(
            error = null,
            nuevos = listOf(
                AdjuntoNuevo.Archivo("informe.pdf", "application/pdf", ByteArray(1_200_000)),
                AdjuntoNuevo.Enlace("https://github.com/equipo/app-reciclaje"),
                AdjuntoNuevo.Nota("Revisen sobre todo la parte de conclusiones, que cambió bastante.")
            ),
            leyendoArchivo = false,
            onAgregarArchivo = {},
            onAgregarEnlace = { true },
            onAgregarNota = { true },
            onQuitarAdjunto = {},
            onEntregar = {},
            onCerrar = {}
        )
    }
}
