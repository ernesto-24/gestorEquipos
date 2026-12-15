package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.modelo.Ciclo
import com.example.gestorequipos.modelo.PlantillaPesos
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.ReglasPlantillas
import com.example.gestorequipos.modelo.Tarea
import com.example.gestorequipos.modelo.Usuario
import com.example.gestorequipos.ui.AvatarUsuario
import com.example.gestorequipos.ui.AvisoDeError
import com.example.gestorequipos.ui.BarraSuperior
import com.example.gestorequipos.ui.BotonDeBarra
import com.example.gestorequipos.ui.CampoDeTexto
import com.example.gestorequipos.ui.Cargando
import com.example.gestorequipos.ui.ChipEstadoTarea
import com.example.gestorequipos.ui.DialogoSimple
import com.example.gestorequipos.ui.Espaciado
import com.example.gestorequipos.ui.EstadoVacio
import com.example.gestorequipos.ui.MenuDeMiembros
import com.example.gestorequipos.ui.Tarjeta
import com.example.gestorequipos.ui.TarjetaError
import com.example.gestorequipos.ui.TituloSeccion
import com.example.gestorequipos.ui.VistaPreviaClaroOscuro
import com.example.gestorequipos.ui.formatoFecha
import com.example.gestorequipos.ui.theme.GestorEquiposTheme
import com.example.gestorequipos.ui.viewmodel.BusquedaUiState
import com.example.gestorequipos.ui.viewmodel.ProyectoUiState
import java.time.LocalDate

private enum class DialogoProyecto {
    MIEMBRO, QUITAR_MIEMBRO, TAREA, CICLO, BORRAR, SALIR,
    ELEGIR_PLANTILLA, CONFIRMAR_PLANTILLA, PLANTILLAS, BORRAR_PLANTILLA, NUEVA_PLANTILLA
}

@Composable
fun ProyectoScreen(
    estado: ProyectoUiState,
    busqueda: BusquedaUiState = BusquedaUiState(),
    onVolver: () -> Unit,
    onAbrirTarea: (tareaId: String) -> Unit,
    onCerrarCiclo: () -> Unit,
    onAgregarMiembro: (usuarioId: String, alTerminar: () -> Unit) -> Unit,
    onBuscarUsuarios: (texto: String) -> Unit = {},
    onLimpiarBusqueda: () -> Unit = {},
    onQuitarMiembro: (miembroId: String, alTerminar: () -> Unit) -> Unit = { _, _ -> },
    onCrearTarea: (titulo: String, descripcion: String, fechaLimite: String, responsableId: String?, alTerminar: () -> Unit) -> Unit,
    onAbrirCiclo: (meta: String, inicio: String, fin: String, coordinadorId: String?, alTerminar: () -> Unit) -> Unit,
    onCambiarEstimacion: (Boolean) -> Unit,
    onCambiarRecompensas: (Boolean) -> Unit,
    onLimpiarError: () -> Unit,
    onCambiarCoordinador: (coordinadorId: String) -> Unit = {},
    onBorrarProyecto: (alTerminar: () -> Unit) -> Unit = {},
    onSalirDelProyecto: (alTerminar: () -> Unit) -> Unit = {},
    onCrearPlantilla: (nombre: String, filas: List<Pair<String, String>>, alTerminar: () -> Unit) -> Unit = { _, _, _ -> },
    onBorrarPlantilla: (plantillaId: String) -> Unit = {},
    onElegirPlantilla: (plantillaId: String, alTerminar: () -> Unit) -> Unit = { _, _ -> }
) {
    val proyecto = estado.proyecto
    val cicloActual = estado.cicloActual
    var dialogo by rememberSaveable { mutableStateOf<DialogoProyecto?>(null) }
    // Id del miembro que se va a quitar (se confirma en un diálogo).
    var miembroAQuitarId by rememberSaveable { mutableStateOf<String?>(null) }
    // Id de la plantilla que se va a usar o a borrar (se confirma en un diálogo).
    var plantillaElegidaId by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val cerrarDialogo = {
        dialogo = null
        onLimpiarError()
    }
    val abrirDialogo = { nuevo: DialogoProyecto ->
        onLimpiarError()
        dialogo = nuevo
    }

    Scaffold(
        topBar = {
            BarraSuperior(titulo = proyecto?.nombre ?: "Proyecto", onVolver = onVolver) {
                // El creador puede borrar el proyecto; los demás miembros, salirse.
                if (proyecto != null && estado.usuario != null) {
                    if (estado.esCreador) {
                        BotonDeBarra("Borrar") { dialogo = DialogoProyecto.BORRAR }
                    } else {
                        BotonDeBarra("Salir") { dialogo = DialogoProyecto.SALIR }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { espacioInterno ->
        if (estado.cargando) {
            Cargando(Modifier.padding(espacioInterno))
            return@Scaffold
        }
        if (proyecto == null) {
            EstadoVacio(
                icono = Icons.Default.Warning,
                titulo = "Este proyecto ya no existe",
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
                SeccionMiembros(
                    miembros = proyecto.miembros,
                    creadorId = proyecto.creador.id,
                    esCreador = estado.esCreador,
                    onAgregarMiembro = { dialogo = DialogoProyecto.MIEMBRO },
                    onQuitarMiembro = { miembro ->
                        miembroAQuitarId = miembro.id
                        dialogo = DialogoProyecto.QUITAR_MIEMBRO
                    }
                )
            }
            item {
                InterruptoresDelProyecto(
                    proyecto = proyecto,
                    editable = estado.esCreador,
                    onCambiarEstimacion = onCambiarEstimacion,
                    onCambiarRecompensas = onCambiarRecompensas,
                    onCambiarPlantilla = { abrirDialogo(DialogoProyecto.ELEGIR_PLANTILLA) },
                    onVerPlantillas = { abrirDialogo(DialogoProyecto.PLANTILLAS) }
                )
            }
            if (cicloActual == null) {
                item {
                    EstadoVacio(
                        icono = Icons.Default.DateRange,
                        titulo = "Este proyecto todavía no tiene ciclos",
                        mensaje = if (estado.esCreador) {
                            "Abre el primero con el botón «Abrir nuevo ciclo»."
                        } else {
                            "Cuando el creador abra un ciclo, aparecerá aquí."
                        }
                    )
                }
            } else {
                item {
                    TarjetaCicloActual(
                        ciclo = cicloActual,
                        miembros = proyecto.miembros,
                        puedeCambiarCoordinador = estado.esCreador && !cicloActual.cerrado,
                        onCambiarCoordinador = onCambiarCoordinador
                    )
                }
                item { TituloSeccion("Tareas del ciclo") }
                if (cicloActual.tareas.isEmpty()) {
                    item {
                        EstadoVacio(
                            icono = Icons.Default.CheckCircle,
                            titulo = "Este ciclo no tiene tareas",
                            mensaje = when {
                                cicloActual.cerrado -> null
                                estado.esCoordinador -> "Agrega la primera con el botón «Nueva tarea»."
                                else -> "Todavía no hay tareas: las crea el coordinador (${cicloActual.coordinador.nombre})."
                            }
                        )
                    }
                }
                items(cicloActual.tareas, key = { it.id }) { tarea ->
                    FilaTarea(tarea, onClick = { onAbrirTarea(tarea.id) })
                }
            }
            item {
                BotonesDelCiclo(
                    cicloActual = cicloActual,
                    esCreador = estado.esCreador,
                    esCoordinador = estado.esCoordinador,
                    onNuevaTarea = { dialogo = DialogoProyecto.TAREA },
                    onCerrarCiclo = onCerrarCiclo,
                    onAbrirNuevoCiclo = { dialogo = DialogoProyecto.CICLO }
                )
            }
        }
    }

    when (dialogo) {
        DialogoProyecto.MIEMBRO -> {
            val cerrarBusqueda = {
                cerrarDialogo()
                onLimpiarBusqueda()
            }
            DialogoAgregarMiembro(
                busqueda = busqueda,
                error = estado.error,
                onBuscar = onBuscarUsuarios,
                onAgregar = { usuarioId -> onAgregarMiembro(usuarioId, cerrarBusqueda) },
                onCerrar = cerrarBusqueda
            )
        }
        DialogoProyecto.QUITAR_MIEMBRO -> {
            val miembro = proyecto?.miembros?.find { it.id == miembroAQuitarId }
            // Si ya no es miembro (por ejemplo, lo quitaron desde otro teléfono) no hay nada que confirmar.
            if (miembro == null) {
                LaunchedEffect(Unit) { cerrarDialogo() }
            } else {
                DialogoSimple(
                    titulo = "¿Quitar a ${miembro.nombre}?",
                    textoConfirmar = "Quitar",
                    onCerrar = cerrarDialogo,
                    onConfirmar = { onQuitarMiembro(miembro.id, cerrarDialogo) },
                    error = estado.error
                ) {
                    Text("Dejará de ver el proyecto y sus tareas quedarán sin responsable.")
                }
            }
        }
        DialogoProyecto.TAREA -> DialogoNuevaTarea(
            error = estado.error,
            ciclo = cicloActual,
            miembros = proyecto?.miembros.orEmpty(),
            onCrear = { titulo, descripcion, fecha, responsableId ->
                onCrearTarea(titulo, descripcion, fecha, responsableId, cerrarDialogo)
            },
            onCerrar = cerrarDialogo
        )
        DialogoProyecto.CICLO -> DialogoNuevoCiclo(
            error = estado.error,
            miembros = proyecto?.miembros.orEmpty(),
            onAbrir = { meta, inicio, fin, coordinadorId -> onAbrirCiclo(meta, inicio, fin, coordinadorId, cerrarDialogo) },
            onCerrar = cerrarDialogo
        )
        DialogoProyecto.BORRAR -> DialogoSimple(
            titulo = "¿Borrar el proyecto?",
            textoConfirmar = "Borrar",
            onCerrar = cerrarDialogo,
            onConfirmar = { onBorrarProyecto { dialogo = null; onLimpiarError(); onVolver() } },
            error = estado.error
        ) {
            Text("Se borrarán sus ciclos, tareas y entregas para todos los miembros. Esto no se puede deshacer.")
        }
        DialogoProyecto.SALIR -> DialogoSimple(
            titulo = "¿Salir del proyecto?",
            textoConfirmar = "Salir",
            onCerrar = cerrarDialogo,
            onConfirmar = { onSalirDelProyecto { dialogo = null; onLimpiarError(); onVolver() } },
            error = estado.error
        ) {
            Text("Dejarás de ver este proyecto y tus tareas quedarán sin responsable. Para volver, alguien tendrá que agregarte otra vez.")
        }
        DialogoProyecto.ELEGIR_PLANTILLA -> DialogoElegirPlantilla(
            plantillas = estado.plantillas,
            actualId = proyecto?.plantilla?.id,
            error = estado.error,
            onElegir = { plantilla ->
                plantillaElegidaId = plantilla.id
                abrirDialogo(DialogoProyecto.CONFIRMAR_PLANTILLA)
            },
            onCerrar = cerrarDialogo
        )
        DialogoProyecto.CONFIRMAR_PLANTILLA -> {
            val plantilla = estado.plantillas.find { it.id == plantillaElegidaId }
            if (plantilla == null) {
                LaunchedEffect(Unit) { abrirDialogo(DialogoProyecto.ELEGIR_PLANTILLA) }
            } else {
                DialogoSimple(
                    titulo = "¿Usar «${plantilla.nombre}»?",
                    textoConfirmar = "Usar",
                    onCerrar = { abrirDialogo(DialogoProyecto.ELEGIR_PLANTILLA) },
                    onConfirmar = { onElegirPlantilla(plantilla.id, cerrarDialogo) },
                    error = estado.error
                ) {
                    Text("Los votos de peso hechos con la plantilla actual dejarán de contar: cada uno tendrá que volver a votar.")
                }
            }
        }
        DialogoProyecto.PLANTILLAS -> DialogoPlantillas(
            plantillas = estado.plantillas,
            actualId = proyecto?.plantilla?.id,
            usuarioId = estado.usuario?.id,
            error = estado.error,
            onBorrar = { plantilla ->
                plantillaElegidaId = plantilla.id
                abrirDialogo(DialogoProyecto.BORRAR_PLANTILLA)
            },
            onNueva = { abrirDialogo(DialogoProyecto.NUEVA_PLANTILLA) },
            onCerrar = cerrarDialogo
        )
        DialogoProyecto.BORRAR_PLANTILLA -> {
            val plantilla = estado.plantillas.find { it.id == plantillaElegidaId }
            if (plantilla == null) {
                LaunchedEffect(Unit) { abrirDialogo(DialogoProyecto.PLANTILLAS) }
            } else {
                DialogoSimple(
                    titulo = "¿Borrar «${plantilla.nombre}»?",
                    textoConfirmar = "Borrar",
                    onCerrar = { abrirDialogo(DialogoProyecto.PLANTILLAS) },
                    // Se vuelve a la lista: si la nube no deja borrarla, el error se ve ahí.
                    onConfirmar = {
                        abrirDialogo(DialogoProyecto.PLANTILLAS)
                        onBorrarPlantilla(plantilla.id)
                    }
                ) {
                    Text("Se borrará para todos. Solo se puede si ningún proyecto la usa.")
                }
            }
        }
        DialogoProyecto.NUEVA_PLANTILLA -> DialogoNuevaPlantilla(
            error = estado.error,
            onCrear = { nombre, filas ->
                onCrearPlantilla(nombre, filas) { abrirDialogo(DialogoProyecto.PLANTILLAS) }
            },
            onCerrar = { abrirDialogo(DialogoProyecto.PLANTILLAS) }
        )
        null -> Unit
    }

    // Con un diálogo abierto el error se ve dentro de él; si no, en un Snackbar.
    AvisoDeError(
        error = estado.error,
        snackbarHostState = snackbarHostState,
        onLimpiar = onLimpiarError,
        habilitado = dialogo == null
    )
}

/** Chips de los miembros. El creador ve el botón para agregar y una ✕ para quitar a los demás. */
@Composable
private fun SeccionMiembros(
    miembros: List<Usuario>,
    creadorId: String,
    esCreador: Boolean,
    onAgregarMiembro: () -> Unit,
    onQuitarMiembro: (Usuario) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(Espaciado.pequeno)) {
        TituloSeccion("Miembros")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            miembros.forEach { miembro ->
                AssistChip(
                    onClick = {},
                    label = { Text(miembro.nombre) },
                    leadingIcon = { AvatarUsuario(miembro, tamano = 24.dp) },
                    trailingIcon = if (esCreador && miembro.id != creadorId) {
                        {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Quitar a ${miembro.nombre}",
                                // El ícono sigue de 18 dp, pero la zona táctil es de 32 dp (lo alto del chip).
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable(onClickLabel = "Quitar a ${miembro.nombre}") { onQuitarMiembro(miembro) }
                                    .padding(7.dp)
                            )
                        }
                    } else {
                        null
                    }
                )
            }
        }
        if (esCreador) {
            TextButton(onClick = onAgregarMiembro) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("Agregar miembro")
            }
        }
    }
}

/** Si no es [editable] (no es el creador), los interruptores se ven pero no se pueden tocar. */
@Composable
private fun InterruptoresDelProyecto(
    proyecto: Proyecto,
    editable: Boolean,
    onCambiarEstimacion: (Boolean) -> Unit,
    onCambiarRecompensas: (Boolean) -> Unit,
    onCambiarPlantilla: () -> Unit,
    onVerPlantillas: () -> Unit
) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = Espaciado.pantalla, vertical = Espaciado.pequeno),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilaInterruptor("Estimación de pesos", proyecto.plantilla != null, editable, onCambiar = onCambiarEstimacion)
            val plantilla = proyecto.plantilla
            if (plantilla != null) {
                Text("Plantilla: ${plantilla.nombre}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    ReglasPlantillas.resumen(plantilla),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Espaciado.pequeno)) {
                if (editable && plantilla != null) {
                    TextButton(onClick = onCambiarPlantilla) { Text("Cambiar plantilla") }
                }
                TextButton(onClick = onVerPlantillas) { Text("Ver plantillas") }
            }
            FilaInterruptor("Recompensas", proyecto.recompensasActivas, editable, onCambiar = onCambiarRecompensas)
            if (!editable) {
                Text(
                    "Solo el creador puede cambiar estas opciones",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FilaInterruptor(texto: String, activado: Boolean, habilitado: Boolean, onCambiar: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = activado, onCheckedChange = onCambiar, enabled = habilitado)
    }
}

/** Si [puedeCambiarCoordinador] (creador y ciclo abierto), muestra el menú para elegir otro coordinador. */
@Composable
private fun TarjetaCicloActual(
    ciclo: Ciclo,
    miembros: List<Usuario>,
    puedeCambiarCoordinador: Boolean,
    onCambiarCoordinador: (coordinadorId: String) -> Unit
) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Espaciado.pantalla),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (ciclo.cerrado) "Último ciclo (cerrado)" else "Ciclo actual",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(ciclo.meta, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Del ${ciclo.inicio.format(formatoFecha)} al ${ciclo.fin.format(formatoFecha)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Coordinador: ${ciclo.coordinador.nombre}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (puedeCambiarCoordinador) {
                MenuDeMiembros(
                    textoBoton = "Cambiar coordinador",
                    miembros = miembros,
                    onElegir = { onCambiarCoordinador(it.id) }
                )
            }
        }
    }
}

/** Texto y datos a la izquierda; el chip de estado siempre a la derecha. */
@Composable
private fun FilaTarea(tarea: Tarea, onClick: () -> Unit) {
    Tarjeta(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Espaciado.pantalla),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = tarea.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (tarea.responsable != null) {
                        AvatarUsuario(tarea.responsable, tamano = 24.dp)
                    }
                    Text(
                        text = tarea.responsable?.nombre ?: "Sin asignar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = if (tarea.responsable != null) Espaciado.pequeno else 0.dp)
                    )
                }
                if (tarea.peso != null) {
                    Text(
                        text = "Peso: ${tarea.peso.etiqueta}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ChipEstadoTarea(tarea.estado)
        }
    }
}

@Composable
private fun BotonesDelCiclo(
    cicloActual: Ciclo?,
    esCreador: Boolean,
    esCoordinador: Boolean,
    onNuevaTarea: () -> Unit,
    onCerrarCiclo: () -> Unit,
    onAbrirNuevoCiclo: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Solo el coordinador del ciclo abierto crea tareas.
        if (esCoordinador && cicloActual != null && !cicloActual.cerrado) {
            OutlinedButton(onClick = onNuevaTarea, modifier = Modifier.fillMaxWidth()) {
                Text("Nueva tarea")
            }
        }
        if (cicloActual != null) {
            Button(onClick = onCerrarCiclo, modifier = Modifier.fillMaxWidth()) {
                Text(
                    when {
                        cicloActual.cerrado -> "Ver cierre del ciclo"
                        esCoordinador -> "Cerrar ciclo"
                        else -> "Ver avance del ciclo"
                    }
                )
            }
        }
        // Solo el creador abre ciclos, y solo cuando no hay uno abierto.
        if (esCreador && (cicloActual == null || cicloActual.cerrado)) {
            OutlinedButton(onClick = onAbrirNuevoCiclo, modifier = Modifier.fillMaxWidth()) {
                Text("Abrir nuevo ciclo")
            }
        }
    }
}

/**
 * Busca usuarios de la app por nombre o correo (como "agregar amigos") y agrega al que se toque.
 * [error] es el error al agregar; el de la búsqueda viene en [busqueda].
 */
@Composable
private fun DialogoAgregarMiembro(
    busqueda: BusquedaUiState,
    error: String?,
    onBuscar: (String) -> Unit,
    onAgregar: (usuarioId: String) -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Agregar miembro") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)) {
                CampoDeTexto("Nombre o correo", busqueda.texto, onCambiar = onBuscar)
                when {
                    !busqueda.textoSuficiente -> TextoAyudaBusqueda("Escribe al menos 2 letras")
                    busqueda.buscando -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Espaciado.pequeno)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        TextoAyudaBusqueda("Buscando…")
                    }
                    busqueda.error != null -> TarjetaError(busqueda.error)
                    busqueda.resultados.isEmpty() -> TextoAyudaBusqueda("No hay usuarios con ese nombre o correo")
                    // Unas 5 filas a la vista; el resto con scroll, sin desbordar el diálogo.
                    else -> Column(
                        modifier = Modifier
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        busqueda.resultados.forEach { usuario ->
                            FilaUsuarioEncontrado(usuario, onClick = { onAgregar(usuario.id) })
                        }
                    }
                }
                if (error != null) TarjetaError(error)
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text("Cerrar") }
        }
    )
}

@Composable
private fun TextoAyudaBusqueda(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun FilaUsuarioEncontrado(usuario: Usuario, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = Espaciado.pequeno),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)
    ) {
        AvatarUsuario(usuario, tamano = 40.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(usuario.nombre, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                usuario.correo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DialogoNuevaTarea(
    error: String?,
    ciclo: Ciclo?,
    miembros: List<Usuario>,
    onCrear: (titulo: String, descripcion: String, fechaLimite: String, responsableId: String?) -> Unit,
    onCerrar: () -> Unit
) {
    var titulo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var fechaLimite by remember { mutableStateOf("") }
    var responsableElegido by remember { mutableStateOf<Usuario?>(null) }
    DialogoSimple(
        titulo = "Nueva tarea",
        textoConfirmar = "Crear",
        onCerrar = onCerrar,
        onConfirmar = { onCrear(titulo, descripcion, fechaLimite, responsableElegido?.id) },
        error = error
    ) {
        CampoDeTexto("Título", titulo, onCambiar = { titulo = it })
        CampoDeTexto("Descripción (opcional)", descripcion, onCambiar = { descripcion = it }, lineas = 3)
        CampoDeTexto("Fecha límite (dd/mm/aaaa)", fechaLimite, onCambiar = { fechaLimite = it })
        if (ciclo != null) {
            Text(
                "Entre el ${ciclo.inicio.format(formatoFecha)} y el ${ciclo.fin.format(formatoFecha)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text("Responsable (opcional)", style = MaterialTheme.typography.labelLarge)
        MenuDeMiembros(
            textoBoton = responsableElegido?.nombre ?: "Sin responsable",
            miembros = miembros,
            onElegir = { responsableElegido = it }
        )
    }
}

@Composable
private fun DialogoNuevoCiclo(
    error: String?,
    miembros: List<Usuario>,
    onAbrir: (meta: String, inicio: String, fin: String, coordinadorId: String?) -> Unit,
    onCerrar: () -> Unit
) {
    var meta by remember { mutableStateOf("") }
    var inicio by remember { mutableStateOf(LocalDate.now().format(formatoFecha)) }
    var fin by remember { mutableStateOf("") }
    var coordinadorElegido by remember { mutableStateOf<Usuario?>(null) }

    DialogoSimple(
        titulo = "Abrir nuevo ciclo",
        textoConfirmar = "Abrir",
        onCerrar = onCerrar,
        onConfirmar = { onAbrir(meta, inicio, fin, coordinadorElegido?.id) },
        error = error
    ) {
        CampoDeTexto("Meta", meta, onCambiar = { meta = it })
        CampoDeTexto("Fecha de inicio (dd/mm/aaaa)", inicio, onCambiar = { inicio = it })
        CampoDeTexto("Fecha de fin (dd/mm/aaaa)", fin, onCambiar = { fin = it })
        Text("Coordinador", style = MaterialTheme.typography.labelLarge)
        MenuDeMiembros(
            textoBoton = coordinadorElegido?.nombre ?: "Elegir coordinador",
            miembros = miembros,
            onElegir = { coordinadorElegido = it }
        )
    }
}

/** El creador toca una plantilla distinta de la actual para usarla en el proyecto. */
@Composable
private fun DialogoElegirPlantilla(
    plantillas: List<PlantillaPesos>,
    actualId: String?,
    error: String?,
    onElegir: (PlantillaPesos) -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Cambiar plantilla") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Espaciado.pequeno)
            ) {
                plantillas.forEach { plantilla ->
                    DatosDePlantilla(
                        plantilla = plantilla,
                        esActual = plantilla.id == actualId,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = plantilla.id != actualId) { onElegir(plantilla) }
                            .padding(vertical = Espaciado.pequeno)
                    )
                }
                if (error != null) TarjetaError(error)
            }
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

/** Todas las plantillas; quien creó una puede borrarla. */
@Composable
private fun DialogoPlantillas(
    plantillas: List<PlantillaPesos>,
    actualId: String?,
    usuarioId: String?,
    error: String?,
    onBorrar: (PlantillaPesos) -> Unit,
    onNueva: () -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Plantillas de peso") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)
            ) {
                // Arriba, para que se vea aunque la lista sea larga.
                if (error != null) TarjetaError(error)
                plantillas.forEach { plantilla ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DatosDePlantilla(plantilla, plantilla.id == actualId, Modifier.weight(1f))
                        if (usuarioId != null && plantilla.creadorId == usuarioId) {
                            IconButton(onClick = { onBorrar(plantilla) }) {
                                Icon(Icons.Default.Close, contentDescription = "Borrar ${plantilla.nombre}")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onNueva) { Text("Nueva plantilla") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cerrar") } }
    )
}

@Composable
private fun DatosDePlantilla(plantilla: PlantillaPesos, esActual: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = if (esActual) "${plantilla.nombre} (actual)" else plantilla.nombre,
            style = MaterialTheme.typography.titleSmall,
            color = if (esActual) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        Text(ReglasPlantillas.resumen(plantilla), style = MaterialTheme.typography.bodySmall)
        Text(
            text = if (plantilla.esDeLaApp) "de la app" else "de ${plantilla.creadorNombre ?: "un usuario"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Nombre y filas de niveles. El scroll lo pone [DialogoSimple]. */
@Composable
private fun DialogoNuevaPlantilla(
    error: String?,
    onCrear: (nombre: String, filas: List<Pair<String, String>>) -> Unit,
    onCerrar: () -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    // ArrayList para que se puedan guardar al girar el teléfono.
    var etiquetas by rememberSaveable { mutableStateOf(arrayListOf("", "", "")) }
    var valores by rememberSaveable { mutableStateOf(arrayListOf("", "", "")) }

    DialogoSimple(
        titulo = "Nueva plantilla",
        textoConfirmar = "Crear",
        onCerrar = onCerrar,
        onConfirmar = { onCrear(nombre, etiquetas.zip(valores)) },
        error = error
    ) {
        CampoDeTexto("Nombre", nombre, onCambiar = { nombre = it })
        etiquetas.indices.forEach { i ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Espaciado.pequeno)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    CampoDeTexto("Etiqueta", etiquetas[i], onCambiar = { texto ->
                        etiquetas = ArrayList(etiquetas).also { it[i] = texto }
                    })
                }
                Box(modifier = Modifier.weight(1f)) {
                    CampoDeTexto("Valor", valores[i], onCambiar = { texto ->
                        valores = ArrayList(valores).also { it[i] = texto }
                    }, teclado = KeyboardType.Number)
                }
                IconButton(
                    onClick = {
                        etiquetas = ArrayList(etiquetas).also { it.removeAt(i) }
                        valores = ArrayList(valores).also { it.removeAt(i) }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Quitar el nivel ${i + 1}")
                }
            }
        }
        TextButton(
            onClick = {
                etiquetas = ArrayList(etiquetas).also { it.add("") }
                valores = ArrayList(valores).also { it.add("") }
            },
            enabled = etiquetas.size < ReglasPlantillas.MAXIMO_NIVELES
        ) {
            Text("+ Nivel")
        }
        Text(
            "Entre 2 y 8 niveles. El valor es un número del 1 al 100; se ordenan de menor a mayor.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaDialogoPlantillas() {
    GestorEquiposTheme {
        DialogoPlantillas(
            plantillas = listOf(DatosEjemplo.plantillaTallas, DatosEjemplo.plantillaFibonacci),
            actualId = DatosEjemplo.plantillaTallas.id,
            usuarioId = DatosEjemplo.ernesto.id,
            error = null,
            onBorrar = {},
            onNueva = {},
            onCerrar = {}
        )
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaProyectoScreen() {
    GestorEquiposTheme {
        ProyectoScreen(
            estado = ProyectoUiState(
                proyecto = DatosEjemplo.proyectoReciclaje,
                usuario = DatosEjemplo.ernesto,
                cargando = false
            ),
            onVolver = {},
            onAbrirTarea = {},
            onCerrarCiclo = {},
            onAgregarMiembro = { _, _ -> },
            onCrearTarea = { _, _, _, _, _ -> },
            onAbrirCiclo = { _, _, _, _, _ -> },
            onCambiarEstimacion = {},
            onCambiarRecompensas = {},
            onLimpiarError = {}
        )
    }
}

/** El proyecto visto por el coordinador del ciclo (bruno): ve "Nueva tarea" y "Cerrar ciclo". */
@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaProyectoCoordinador() {
    GestorEquiposTheme {
        ProyectoScreen(
            estado = ProyectoUiState(
                proyecto = DatosEjemplo.proyectoReciclaje,
                usuario = DatosEjemplo.bruno,
                cargando = false
            ),
            onVolver = {},
            onAbrirTarea = {},
            onCerrarCiclo = {},
            onAgregarMiembro = { _, _ -> },
            onCrearTarea = { _, _, _, _, _ -> },
            onAbrirCiclo = { _, _, _, _, _ -> },
            onCambiarEstimacion = {},
            onCambiarRecompensas = {},
            onLimpiarError = {}
        )
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaProyectoSinCiclos() {
    GestorEquiposTheme {
        ProyectoScreen(
            estado = ProyectoUiState(
                proyecto = DatosEjemplo.proyectoReciclaje.copy(ciclos = emptyList()),
                cargando = false
            ),
            onVolver = {},
            onAbrirTarea = {},
            onCerrarCiclo = {},
            onAgregarMiembro = { _, _ -> },
            onCrearTarea = { _, _, _, _, _ -> },
            onAbrirCiclo = { _, _, _, _, _ -> },
            onCambiarEstimacion = {},
            onCambiarRecompensas = {},
            onLimpiarError = {}
        )
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaDialogoAgregarMiembro() {
    GestorEquiposTheme {
        DialogoAgregarMiembro(
            busqueda = BusquedaUiState(
                texto = "ro",
                resultados = listOf(DatosEjemplo.ana, DatosEjemplo.camila, DatosEjemplo.diego)
            ),
            error = null,
            onBuscar = {},
            onAgregar = {},
            onCerrar = {}
        )
    }
}
