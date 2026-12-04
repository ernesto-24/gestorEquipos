package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.Usuario
import com.example.gestorequipos.ui.AvatarUsuario
import com.example.gestorequipos.ui.AvisoDeError
import com.example.gestorequipos.ui.BarraSuperior
import com.example.gestorequipos.ui.BotonDeBarra
import com.example.gestorequipos.ui.CampoDeTexto
import com.example.gestorequipos.ui.Cargando
import com.example.gestorequipos.ui.DialogoSimple
import com.example.gestorequipos.ui.Espaciado
import com.example.gestorequipos.ui.EstadoVacio
import com.example.gestorequipos.ui.Tarjeta
import com.example.gestorequipos.ui.TituloSeccion
import com.example.gestorequipos.ui.VistaPreviaClaroOscuro
import com.example.gestorequipos.ui.theme.GestorEquiposTheme
import com.example.gestorequipos.ui.viewmodel.MisProyectosUiState

@Composable
fun MisProyectosScreen(
    estado: MisProyectosUiState,
    onAbrirProyecto: (proyectoId: String) -> Unit,
    onCrearProyecto: (nombre: String, alCrear: () -> Unit) -> Unit,
    onHaztePremium: () -> Unit,
    onElegirAvatar: () -> Unit,
    onCerrarSesion: () -> Unit,
    onLimpiarError: () -> Unit
) {
    var mostrarDialogoCrear by rememberSaveable { mutableStateOf(false) }
    val usuario = estado.usuario
    val snackbarHostState = remember { SnackbarHostState() }

    val irAPremium = {
        onLimpiarError()
        mostrarDialogoCrear = false
        onHaztePremium()
    }
    val accionPremium = if (estado.limiteAlcanzado) "Ver Premium" to irAPremium else null

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = "Mis proyectos",
                acciones = { BotonDeBarra("Cerrar sesión", onCerrarSesion) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { mostrarDialogoCrear = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Crear proyecto") }
            )
        }
    ) { espacioInterno ->
        if (estado.cargando || usuario == null) {
            Cargando(Modifier.padding(espacioInterno))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterno),
            contentPadding = PaddingValues(
                start = Espaciado.pantalla,
                top = Espaciado.pantalla,
                end = Espaciado.pantalla,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)
        ) {
            item { CabeceraUsuario(usuario, onElegirAvatar) }
            if (estado.proyectos.isEmpty()) {
                item {
                    EstadoVacio(
                        icono = Icons.Default.Home,
                        titulo = "Todavía no tienes proyectos",
                        mensaje = "Toca «Crear proyecto» para empezar con tu equipo."
                    )
                }
            } else {
                item { TituloSeccion("Tus proyectos") }
            }
            items(estado.proyectos, key = { it.id }) { proyecto ->
                TarjetaProyecto(proyecto, onClick = { onAbrirProyecto(proyecto.id) })
            }
            if (usuario.plan.conAnuncios) {
                item { RecuadroAnuncio() }
                item {
                    Button(onClick = onHaztePremium, modifier = Modifier.fillMaxWidth()) {
                        Text("Hazte Premium")
                    }
                }
            }
        }
    }

    if (mostrarDialogoCrear) {
        DialogoCrearProyecto(
            error = estado.error,
            accionError = accionPremium,
            onCrear = { nombre -> onCrearProyecto(nombre) { mostrarDialogoCrear = false } },
            onCerrar = {
                mostrarDialogoCrear = false
                onLimpiarError()
            }
        )
    }

    // Con el diálogo abierto el error se ve dentro de él; si no, en un Snackbar.
    AvisoDeError(
        error = estado.error,
        snackbarHostState = snackbarHostState,
        onLimpiar = onLimpiarError,
        habilitado = !mostrarDialogoCrear,
        accion = accionPremium
    )
}

@Composable
private fun CabeceraUsuario(usuario: Usuario, onElegirAvatar: () -> Unit) {
    Tarjeta(
        modifier = Modifier.fillMaxWidth(),
        colores = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            modifier = Modifier.padding(Espaciado.pantalla),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarUsuario(
                usuario = usuario,
                tamano = 56.dp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClickLabel = "Cambiar avatar", onClick = onElegirAvatar)
            )
            Column(modifier = Modifier.padding(start = Espaciado.pantalla)) {
                Text(
                    text = "Hola, ${usuario.nombre}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Toca tu avatar para cambiarlo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun DialogoCrearProyecto(
    error: String?,
    accionError: Pair<String, () -> Unit>?,
    onCrear: (String) -> Unit,
    onCerrar: () -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    DialogoSimple(
        titulo = "Crear proyecto",
        textoConfirmar = "Crear",
        onCerrar = onCerrar,
        onConfirmar = { onCrear(nombre) },
        error = error,
        accionError = accionError
    ) {
        CampoDeTexto("Nombre del proyecto", nombre, onCambiar = { nombre = it })
    }
}

@Composable
private fun TarjetaProyecto(proyecto: Proyecto, onClick: () -> Unit) {
    Tarjeta(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Espaciado.pantalla),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(proyecto.nombre, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${proyecto.miembros.size} miembros",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val cicloActual = proyecto.ciclos.lastOrNull()
            Text(
                text = if (cicloActual != null) "Meta: ${cicloActual.meta}" else "Sin ciclos todavía",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun RecuadroAnuncio() {
    Tarjeta(
        modifier = Modifier.fillMaxWidth(),
        colores = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Anuncio",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaMisProyectosScreen() {
    GestorEquiposTheme {
        MisProyectosScreen(
            estado = MisProyectosUiState(
                usuario = DatosEjemplo.usuarioActual,
                proyectos = DatosEjemplo.proyectos,
                cargando = false
            ),
            onAbrirProyecto = {},
            onCrearProyecto = { _, _ -> },
            onHaztePremium = {},
            onElegirAvatar = {},
            onCerrarSesion = {},
            onLimpiarError = {}
        )
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaMisProyectosVacio() {
    GestorEquiposTheme {
        MisProyectosScreen(
            estado = MisProyectosUiState(
                usuario = DatosEjemplo.usuarioActual,
                proyectos = emptyList(),
                cargando = false
            ),
            onAbrirProyecto = {},
            onCrearProyecto = { _, _ -> },
            onHaztePremium = {},
            onElegirAvatar = {},
            onCerrarSesion = {},
            onLimpiarError = {}
        )
    }
}
