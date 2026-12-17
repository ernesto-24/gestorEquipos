package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.modelo.EntradaHistorialAvatar
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.TipoPlan
import com.example.gestorequipos.modelo.Usuario
import com.example.gestorequipos.ui.AvatarConImagen
import com.example.gestorequipos.ui.AvatarUsuario
import com.example.gestorequipos.ui.BarraSuperior
import com.example.gestorequipos.ui.CampoDeTexto
import com.example.gestorequipos.ui.Cargando
import com.example.gestorequipos.ui.ColorVerde
import com.example.gestorequipos.ui.DialogoSimple
import com.example.gestorequipos.ui.Espaciado
import com.example.gestorequipos.ui.EstadoVacio
import com.example.gestorequipos.ui.Etiqueta
import com.example.gestorequipos.ui.Tarjeta
import com.example.gestorequipos.ui.TituloSeccion
import com.example.gestorequipos.ui.VistaPreviaClaroOscuro
import com.example.gestorequipos.ui.formatoFechaHora
import com.example.gestorequipos.ui.theme.GestorEquiposTheme
import com.example.gestorequipos.ui.viewmodel.EliminarCuentaUiState
import com.example.gestorequipos.ui.viewmodel.PerfilUiState
import java.time.LocalDateTime

/** Página personal: datos del usuario y el historial de los avatares que ha tenido. */
@Composable
fun PerfilScreen(
    estado: PerfilUiState,
    onCambiarAvatar: () -> Unit,
    onReintentar: () -> Unit,
    onVolver: () -> Unit,
    eliminarCuenta: EliminarCuentaUiState = EliminarCuentaUiState(),
    onEliminarCuenta: (contrasena: String) -> Unit = {},
    onLimpiarErrorEliminarCuenta: () -> Unit = {},
    onPracticaApi: () -> Unit = {},
    onPracticaRoom: () -> Unit = {}
) {
    var mostrarDialogoEliminar by rememberSaveable { mutableStateOf(false) }
    if (mostrarDialogoEliminar) {
        DialogoEliminarCuenta(
            estado = eliminarCuenta,
            onConfirmar = onEliminarCuenta,
            onCerrar = {
                mostrarDialogoEliminar = false
                onLimpiarErrorEliminarCuenta()
            }
        )
    }
    Scaffold(
        topBar = { BarraSuperior(titulo = "Mi perfil", onVolver = onVolver) }
    ) { espacioInterno ->
        val usuario = estado.usuario
        if (usuario == null) {
            Cargando(Modifier.padding(espacioInterno))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterno),
            contentPadding = PaddingValues(Espaciado.pantalla),
            verticalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)
        ) {
            item { CabeceraPerfil(usuario, onCambiarAvatar) }
            item { TituloSeccion("Historial de avatares", Modifier.padding(top = Espaciado.pequeno)) }
            when {
                estado.cargando -> item { Cargando() }
                estado.sinConexion -> item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        EstadoVacio(
                            icono = Icons.Default.Warning,
                            titulo = "Sin conexión",
                            mensaje = "El historial se guarda en la nube. Revisa tu internet."
                        )
                        OutlinedButton(onClick = onReintentar) { Text("Reintentar") }
                    }
                }
                estado.historial.isEmpty() -> item {
                    EstadoVacio(
                        icono = Icons.Default.Face,
                        titulo = "Todavía no hay historial",
                        mensaje = "Cada avatar que elijas quedará guardado aquí."
                    )
                }
                else -> items(estado.historial, key = { it.id }) { entrada ->
                    FilaHistorial(
                        entrada = entrada,
                        usuario = usuario,
                        esActual = entrada == estado.historial.first()
                    )
                }
            }
            // Accesos a los moldes de práctica (Retrofit y Room).
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Espaciado.pantalla),
                    horizontalArrangement = Arrangement.spacedBy(Espaciado.pequeno)
                ) {
                    OutlinedButton(onClick = onPracticaApi, modifier = Modifier.weight(1f)) { Text("Práctica: API") }
                    OutlinedButton(onClick = onPracticaRoom, modifier = Modifier.weight(1f)) { Text("Práctica: Room") }
                }
            }
            item {
                TextButton(
                    onClick = { mostrarDialogoEliminar = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Espaciado.pantalla)
                ) {
                    Text("Eliminar mi cuenta", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun CabeceraPerfil(usuario: Usuario, onCambiarAvatar: () -> Unit) {
    Tarjeta(
        modifier = Modifier.fillMaxWidth(),
        colores = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Espaciado.pantalla),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AvatarUsuario(usuario, tamano = 96.dp)
            Text(
                text = usuario.nombre,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = usuario.correo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = if (usuario.plan == TipoPlan.PREMIUM) "Plan Premium" else "Plan gratis",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Button(onClick = onCambiarAvatar, modifier = Modifier.padding(top = Espaciado.pequeno)) {
                Text("Cambiar avatar")
            }
        }
    }
}

/** Pide la contraseña antes de borrar la cuenta: es permanente y Firebase exige confirmarla. */
@Composable
private fun DialogoEliminarCuenta(
    estado: EliminarCuentaUiState,
    onConfirmar: (contrasena: String) -> Unit,
    onCerrar: () -> Unit
) {
    var contrasena by rememberSaveable { mutableStateOf("") }
    DialogoSimple(
        titulo = "¿Eliminar tu cuenta?",
        textoConfirmar = if (estado.eliminando) "Eliminando…" else "Eliminar",
        onCerrar = { if (!estado.eliminando) onCerrar() },
        onConfirmar = { if (!estado.eliminando) onConfirmar(contrasena) },
        error = estado.error
    ) {
        Text(
            "Se borrará tu cuenta y ya no podrás iniciar sesión con este correo. " +
                "Esto no se puede deshacer. Escribe tu contraseña para confirmar."
        )
        CampoDeTexto(etiqueta = "Contraseña", valor = contrasena, onCambiar = { contrasena = it }, esContrasena = true)
    }
}

@Composable
private fun FilaHistorial(entrada: EntradaHistorialAvatar, usuario: Usuario, esActual: Boolean) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Espaciado.pantalla),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)
        ) {
            // Sin imagen (se eligió sin internet) se ven las iniciales.
            AvatarConImagen(entrada.imagen, usuario, tamano = 48.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(entrada.estilo.nombreVisible, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Desde ${entrada.desde.format(formatoFechaHora)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (esActual) Etiqueta("Actual", ColorVerde)
        }
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaPerfilScreen() {
    val ahora = LocalDateTime.of(2026, 12, 7, 10, 30)
    GestorEquiposTheme {
        PerfilScreen(
            estado = PerfilUiState(
                usuario = DatosEjemplo.ernesto,
                historial = listOf(
                    EntradaHistorialAvatar(3, EstiloAvatar.ADVENTURER, null, ahora),
                    EntradaHistorialAvatar(2, EstiloAvatar.BOTTTS, null, ahora.minusDays(3)),
                    EntradaHistorialAvatar(1, EstiloAvatar.LORELEI, null, ahora.minusDays(20))
                ),
                cargando = false
            ),
            onCambiarAvatar = {},
            onReintentar = {},
            onVolver = {}
        )
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaPerfilSinConexion() {
    GestorEquiposTheme {
        PerfilScreen(
            estado = PerfilUiState(usuario = DatosEjemplo.ernesto, cargando = false, sinConexion = true),
            onCambiarAvatar = {},
            onReintentar = {},
            onVolver = {}
        )
    }
}
