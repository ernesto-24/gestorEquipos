package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.modelo.Adjunto
import com.example.gestorequipos.modelo.Entrega
import com.example.gestorequipos.modelo.NivelPeso
import com.example.gestorequipos.modelo.PlantillaPesos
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
    onEntregar: (mensaje: String, adjuntos: List<Adjunto>, alTerminar: () -> Unit) -> Unit,
    onRevisar: (entregaId: String, aprobada: Boolean) -> Unit,
    onLimpiarError: () -> Unit
) {
    val tarea = estado.tarea
    val miembros = estado.proyecto?.miembros.orEmpty()
    val plantilla = estado.proyecto?.plantilla
    var mostrarDialogoEntrega by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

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
                TarjetaEntrega(entrega, onRevisar = { aprobada -> onRevisar(entrega.id, aprobada) })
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
            onEnviar = { mensaje, adjuntos -> onEntregar(mensaje, adjuntos) { mostrarDialogoEntrega = false } },
            onCerrar = {
                mostrarDialogoEntrega = false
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
private fun TarjetaEntrega(entrega: Entrega, onRevisar: (aprobada: Boolean) -> Unit) {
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
                FilaAdjunto(adjunto)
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

@Composable
private fun FilaAdjunto(adjunto: Adjunto) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(iconoDeAdjunto(adjunto.tipo), contentDescription = textoDeTipoAdjunto(adjunto.tipo))
        Text(adjunto.contenido, modifier = Modifier.padding(start = 8.dp))
    }
}

private fun iconoDeAdjunto(tipo: TipoAdjunto): ImageVector {
    return when (tipo) {
        TipoAdjunto.PDF -> Icons.Default.Info
        TipoAdjunto.ENLACE -> Icons.Default.Share
        TipoAdjunto.NOTA -> Icons.Default.Edit
    }
}

private fun textoDeTipoAdjunto(tipo: TipoAdjunto): String {
    return when (tipo) {
        TipoAdjunto.PDF -> "PDF"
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

@Composable
private fun DialogoNuevaEntrega(
    error: String?,
    onEnviar: (mensaje: String, adjuntos: List<Adjunto>) -> Unit,
    onCerrar: () -> Unit
) {
    var mensaje by remember { mutableStateOf("") }
    var tipoElegido by remember { mutableStateOf(TipoAdjunto.PDF) }
    var contenido by remember { mutableStateOf("") }

    DialogoSimple(
        titulo = "Nueva entrega",
        textoConfirmar = "Enviar",
        onCerrar = onCerrar,
        onConfirmar = {
            val adjuntos = if (contenido.isBlank()) emptyList() else listOf(Adjunto(tipoElegido, contenido.trim()))
            onEnviar(mensaje, adjuntos)
        },
        error = error
    ) {
        CampoDeTexto("Mensaje", mensaje, onCambiar = { mensaje = it })
        Text("Tipo de adjunto", style = MaterialTheme.typography.labelLarge)
        SelectorTipoAdjunto(tipoElegido, onElegir = { tipoElegido = it })
        CampoDeTexto("Contenido del adjunto", contenido, onCambiar = { contenido = it })
    }
}

@Composable
private fun SelectorTipoAdjunto(tipoElegido: TipoAdjunto, onElegir: (TipoAdjunto) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TipoAdjunto.entries.forEach { tipo ->
            FilterChip(
                selected = tipo == tipoElegido,
                onClick = { onElegir(tipo) },
                label = { Text(textoDeTipoAdjunto(tipo)) }
            )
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
            onEntregar = { _, _, _ -> },
            onRevisar = { _, _ -> },
            onLimpiarError = {}
        )
    }
}
