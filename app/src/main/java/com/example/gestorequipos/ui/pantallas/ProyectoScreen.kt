package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.modelo.Ciclo
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.Tarea
import com.example.gestorequipos.modelo.Usuario
import com.example.gestorequipos.ui.BarraSuperior
import com.example.gestorequipos.ui.CampoDeTexto
import com.example.gestorequipos.ui.Cargando
import com.example.gestorequipos.ui.ChipEstadoTarea
import com.example.gestorequipos.ui.DialogoError
import com.example.gestorequipos.ui.DialogoSimple
import com.example.gestorequipos.ui.MenuDeMiembros
import com.example.gestorequipos.ui.formatoFecha
import com.example.gestorequipos.ui.theme.GestorEquiposTheme
import com.example.gestorequipos.ui.viewmodel.ProyectoUiState

private enum class DialogoProyecto { MIEMBRO, TAREA, CICLO }

@Composable
fun ProyectoScreen(
    estado: ProyectoUiState,
    onVolver: () -> Unit,
    onAbrirTarea: (tareaId: String) -> Unit,
    onCerrarCiclo: () -> Unit,
    onAgregarMiembro: (correo: String, alTerminar: () -> Unit) -> Unit,
    onCrearTarea: (titulo: String, fechaLimite: String, alTerminar: () -> Unit) -> Unit,
    onAbrirCiclo: (meta: String, inicio: String, fin: String, coordinadorId: String?, alTerminar: () -> Unit) -> Unit,
    onCambiarEstimacion: (Boolean) -> Unit,
    onCambiarRecompensas: (Boolean) -> Unit,
    onLimpiarError: () -> Unit
) {
    val proyecto = estado.proyecto
    val cicloActual = estado.cicloActual
    var dialogo by rememberSaveable { mutableStateOf<DialogoProyecto?>(null) }
    val cerrarDialogo = { dialogo = null }

    Scaffold(
        topBar = { BarraSuperior(titulo = proyecto?.nombre ?: "Proyecto", onVolver = onVolver) }
    ) { espacioInterno ->
        if (estado.cargando) {
            Cargando(Modifier.padding(espacioInterno))
            return@Scaffold
        }
        if (proyecto == null) {
            Text("Este proyecto ya no existe.", modifier = Modifier.padding(espacioInterno).padding(16.dp))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SeccionMiembros(proyecto.miembros, onAgregarMiembro = { dialogo = DialogoProyecto.MIEMBRO })
            }
            item {
                InterruptoresDelProyecto(proyecto, onCambiarEstimacion, onCambiarRecompensas)
            }
            if (cicloActual == null) {
                item { Text("Este proyecto todavía no tiene ciclos. Abre el primero.") }
            } else {
                item { TarjetaCicloActual(cicloActual) }
                item { Text("Tareas del ciclo", style = MaterialTheme.typography.titleMedium) }
                if (cicloActual.tareas.isEmpty()) {
                    item { Text("Todavía no hay tareas.") }
                }
                items(cicloActual.tareas, key = { it.id }) { tarea ->
                    FilaTarea(tarea, onClick = { onAbrirTarea(tarea.id) })
                }
            }
            item {
                BotonesDelCiclo(
                    cicloActual = cicloActual,
                    onNuevaTarea = { dialogo = DialogoProyecto.TAREA },
                    onCerrarCiclo = onCerrarCiclo,
                    onAbrirNuevoCiclo = { dialogo = DialogoProyecto.CICLO }
                )
            }
        }
    }

    when (dialogo) {
        DialogoProyecto.MIEMBRO -> DialogoAgregarMiembro(
            onAgregar = { correo -> onAgregarMiembro(correo, cerrarDialogo) },
            onCerrar = cerrarDialogo
        )
        DialogoProyecto.TAREA -> DialogoNuevaTarea(
            onCrear = { titulo, fecha -> onCrearTarea(titulo, fecha, cerrarDialogo) },
            onCerrar = cerrarDialogo
        )
        DialogoProyecto.CICLO -> DialogoNuevoCiclo(
            miembros = proyecto?.miembros.orEmpty(),
            onAbrir = { meta, inicio, fin, coordinadorId -> onAbrirCiclo(meta, inicio, fin, coordinadorId, cerrarDialogo) },
            onCerrar = cerrarDialogo
        )
        null -> Unit
    }

    if (estado.error != null) {
        DialogoError(mensaje = estado.error, onCerrar = onLimpiarError)
    }
}

@Composable
private fun SeccionMiembros(miembros: List<Usuario>, onAgregarMiembro: () -> Unit) {
    Column {
        Text("Miembros", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            miembros.forEach { miembro ->
                AssistChip(
                    onClick = {},
                    label = { Text(miembro.nombre) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(AssistChipDefaults.IconSize)
                        )
                    }
                )
            }
        }
        TextButton(onClick = onAgregarMiembro) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text("Agregar miembro")
        }
    }
}

@Composable
private fun InterruptoresDelProyecto(
    proyecto: Proyecto,
    onCambiarEstimacion: (Boolean) -> Unit,
    onCambiarRecompensas: (Boolean) -> Unit
) {
    Column {
        FilaInterruptor("Estimación de pesos", proyecto.plantilla != null, onCambiar = onCambiarEstimacion)
        FilaInterruptor("Recompensas", proyecto.recompensasActivas, onCambiar = onCambiarRecompensas)
    }
}

@Composable
private fun FilaInterruptor(texto: String, activado: Boolean, onCambiar: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, modifier = Modifier.weight(1f))
        Switch(checked = activado, onCheckedChange = onCambiar)
    }
}

@Composable
private fun TarjetaCicloActual(ciclo: Ciclo) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (ciclo.cerrado) "Último ciclo (cerrado)" else "Ciclo actual", style = MaterialTheme.typography.titleMedium)
            Text("Meta: ${ciclo.meta}")
            Text("Del ${ciclo.inicio.format(formatoFecha)} al ${ciclo.fin.format(formatoFecha)}")
            Text("Coordinador: ${ciclo.coordinador.nombre}")
        }
    }
}

@Composable
private fun FilaTarea(tarea: Tarea, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                Text(tarea.titulo, style = MaterialTheme.typography.titleSmall)
                Text(tarea.responsable?.nombre ?: "Sin asignar", style = MaterialTheme.typography.bodySmall)
                if (tarea.peso != null) {
                    Text("Peso: ${tarea.peso.etiqueta}", style = MaterialTheme.typography.bodySmall)
                }
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize)
                )
                ChipEstadoTarea(tarea.estado)
            }
        }
    }
}

@Composable
private fun BotonesDelCiclo(
    cicloActual: Ciclo?,
    onNuevaTarea: () -> Unit,
    onCerrarCiclo: () -> Unit,
    onAbrirNuevoCiclo: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (cicloActual != null && !cicloActual.cerrado) {
            OutlinedButton(onClick = onNuevaTarea, modifier = Modifier.fillMaxWidth()) {
                Text("Nueva tarea")
            }
        }
        if (cicloActual != null) {
            Button(onClick = onCerrarCiclo, modifier = Modifier.fillMaxWidth()) {
                Text(if (cicloActual.cerrado) "Ver cierre del ciclo" else "Cerrar ciclo")
            }
        }
        OutlinedButton(onClick = onAbrirNuevoCiclo, modifier = Modifier.fillMaxWidth()) {
            Text("Abrir nuevo ciclo")
        }
    }
}

@Composable
private fun DialogoAgregarMiembro(onAgregar: (String) -> Unit, onCerrar: () -> Unit) {
    var correo by remember { mutableStateOf("") }
    DialogoSimple(
        titulo = "Agregar miembro",
        textoConfirmar = "Agregar",
        onCerrar = onCerrar,
        onConfirmar = { onAgregar(correo) }
    ) {
        CampoDeTexto("Correo del miembro", correo, onCambiar = { correo = it })
    }
}

@Composable
private fun DialogoNuevaTarea(onCrear: (titulo: String, fechaLimite: String) -> Unit, onCerrar: () -> Unit) {
    var titulo by remember { mutableStateOf("") }
    var fechaLimite by remember { mutableStateOf("") }
    DialogoSimple(
        titulo = "Nueva tarea",
        textoConfirmar = "Crear",
        onCerrar = onCerrar,
        onConfirmar = { onCrear(titulo, fechaLimite) }
    ) {
        CampoDeTexto("Título", titulo, onCambiar = { titulo = it })
        CampoDeTexto("Fecha límite (dd/mm/aaaa)", fechaLimite, onCambiar = { fechaLimite = it })
    }
}

@Composable
private fun DialogoNuevoCiclo(
    miembros: List<Usuario>,
    onAbrir: (meta: String, inicio: String, fin: String, coordinadorId: String?) -> Unit,
    onCerrar: () -> Unit
) {
    var meta by remember { mutableStateOf("") }
    var inicio by remember { mutableStateOf("") }
    var fin by remember { mutableStateOf("") }
    var coordinadorElegido by remember { mutableStateOf<Usuario?>(null) }

    DialogoSimple(
        titulo = "Abrir nuevo ciclo",
        textoConfirmar = "Abrir",
        onCerrar = onCerrar,
        onConfirmar = { onAbrir(meta, inicio, fin, coordinadorElegido?.id) }
    ) {
        CampoDeTexto("Meta", meta, onCambiar = { meta = it })
        CampoDeTexto("Fecha de inicio (dd/mm/aaaa)", inicio, onCambiar = { inicio = it })
        CampoDeTexto("Fecha de fin (dd/mm/aaaa)", fin, onCambiar = { fin = it })
        Text("Coordinador")
        MenuDeMiembros(
            textoBoton = coordinadorElegido?.nombre ?: "Elegir coordinador",
            miembros = miembros,
            onElegir = { coordinadorElegido = it }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun VistaPreviaProyectoScreen() {
    GestorEquiposTheme {
        ProyectoScreen(
            estado = ProyectoUiState(proyecto = DatosEjemplo.proyectoReciclaje, cargando = false),
            onVolver = {},
            onAbrirTarea = {},
            onCerrarCiclo = {},
            onAgregarMiembro = { _, _ -> },
            onCrearTarea = { _, _, _ -> },
            onAbrirCiclo = { _, _, _, _, _ -> },
            onCambiarEstimacion = {},
            onCambiarRecompensas = {},
            onLimpiarError = {}
        )
    }
}
