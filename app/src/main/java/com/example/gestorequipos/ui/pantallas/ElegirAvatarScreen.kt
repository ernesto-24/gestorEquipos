package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.Usuario
import com.example.gestorequipos.ui.AvatarConImagen
import com.example.gestorequipos.ui.AvatarUsuario
import com.example.gestorequipos.ui.BarraSuperior
import com.example.gestorequipos.ui.theme.GestorEquiposTheme
import com.example.gestorequipos.ui.viewmodel.AvatarUiState

@Composable
fun ElegirAvatarScreen(
    usuario: Usuario,
    estado: AvatarUiState,
    onPrevisualizar: (EstiloAvatar) -> Unit,
    onGuardar: (EstiloAvatar) -> Unit,
    onVolver: () -> Unit
) {
    var elegido by rememberSaveable(usuario.id) { mutableStateOf(usuario.estiloAvatar) }

    // Pide la vista previa de los 5 estilos; los que ya se descargaron no se piden otra vez.
    LaunchedEffect(usuario.id) {
        EstiloAvatar.entries.forEach(onPrevisualizar)
    }

    val faltanVistasPrevias = estado.usuarioId == usuario.id &&
        estado.cargando.isEmpty() &&
        EstiloAvatar.entries.any { it !in estado.previsualizaciones }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Elegir avatar", onVolver = onVolver) },
        bottomBar = {
            Button(
                onClick = { onGuardar(elegido) },
                enabled = !estado.guardando,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Text("Guardar")
            }
        }
    ) { espacioInterno ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                AvatarActual(usuario)
            }
            if (faltanVistasPrevias) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "Sin conexión: no se pueden mostrar todas las vistas previas, pero puedes elegir un estilo igualmente.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            items(EstiloAvatar.entries, key = { it.name }) { estilo ->
                TarjetaEstilo(
                    estilo = estilo,
                    usuario = usuario,
                    imagen = estado.previsualizaciones[estilo],
                    cargando = estilo in estado.cargando,
                    seleccionado = estilo == elegido,
                    onClick = { elegido = estilo }
                )
            }
        }
    }
}

@Composable
private fun AvatarActual(usuario: Usuario) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AvatarUsuario(usuario, tamano = 96.dp)
        Text(usuario.nombre, style = MaterialTheme.typography.titleMedium)
        Text("Estilo actual: ${usuario.estiloAvatar.nombreVisible}", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TarjetaEstilo(
    estilo: EstiloAvatar,
    usuario: Usuario,
    imagen: ByteArray?,
    cargando: Boolean,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        border = if (seleccionado) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                AvatarConImagen(imagen = imagen, usuario = usuario, tamano = 72.dp)
                if (cargando) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (seleccionado) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Seleccionado",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(18.dp)
                    )
                }
                Text(estilo.nombreVisible, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun VistaPreviaElegirAvatarScreen() {
    GestorEquiposTheme {
        ElegirAvatarScreen(
            usuario = DatosEjemplo.ernesto,
            estado = AvatarUiState(),
            onPrevisualizar = {},
            onGuardar = {},
            onVolver = {}
        )
    }
}
