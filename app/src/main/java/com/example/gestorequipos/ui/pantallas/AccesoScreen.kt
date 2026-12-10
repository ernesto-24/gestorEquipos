package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.ui.CampoDeTexto
import com.example.gestorequipos.ui.Espaciado
import com.example.gestorequipos.ui.LogoApp
import com.example.gestorequipos.ui.Tarjeta
import com.example.gestorequipos.ui.TarjetaError
import com.example.gestorequipos.ui.VistaPreviaClaroOscuro
import com.example.gestorequipos.ui.theme.GestorEquiposTheme
import com.example.gestorequipos.ui.viewmodel.AccesoUiState

@Composable
fun AccesoScreen(
    estado: AccesoUiState,
    onIniciarSesion: (correo: String, contrasena: String) -> Unit,
    onRegistrarse: (nombre: String, correo: String, contrasena: String) -> Unit,
    onRecuperarContrasena: (correo: String) -> Unit,
    onCambiarModo: () -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }

    val fondo = Brush.verticalGradient(
        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.background)
    )

    Scaffold { espacioInterno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(fondo)
                .padding(espacioInterno)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LogoApp(tamano = 88.dp)
            Spacer(Modifier.height(Espaciado.pantalla))
            Text(
                text = "Gestor de Equipos",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (estado.modoRegistro) "Crea tu cuenta para empezar" else "Organiza el trabajo de tu equipo",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(Espaciado.pantalla + 8.dp))

            Tarjeta(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)
                ) {
                    Text(
                        text = if (estado.modoRegistro) "Registrarse" else "Iniciar sesión",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (estado.modoRegistro) {
                        CampoDeTexto("Nombre", nombre, onCambiar = { nombre = it }, icono = Icons.Default.Person)
                    }
                    CampoDeTexto(
                        etiqueta = "Correo",
                        valor = correo,
                        onCambiar = { correo = it },
                        icono = Icons.Default.Email,
                        teclado = KeyboardType.Email
                    )
                    CampoDeTexto(
                        etiqueta = "Contraseña",
                        valor = contrasena,
                        onCambiar = { contrasena = it },
                        esContrasena = true,
                        icono = Icons.Default.Lock
                    )
                    if (estado.error != null) {
                        TarjetaError(estado.error)
                    }
                    if (estado.info != null) {
                        Text(
                            text = estado.info,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Button(
                        onClick = {
                            if (estado.modoRegistro) onRegistrarse(nombre, correo, contrasena)
                            else onIniciarSesion(correo, contrasena)
                        },
                        enabled = !estado.cargando,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (estado.cargando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                text = if (estado.modoRegistro) "Registrarse" else "Iniciar sesión",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    if (!estado.modoRegistro) {
                        TextButton(
                            onClick = { onRecuperarContrasena(correo) },
                            enabled = !estado.cargando,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Olvidé mi contraseña")
                        }
                    }
                }
            }
            Spacer(Modifier.height(Espaciado.pequeno))
            TextButton(onClick = onCambiarModo) {
                Text(
                    text = if (estado.modoRegistro) "¿Ya tienes cuenta? Inicia sesión" else "¿No tienes cuenta? Regístrate",
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaAccesoScreen() {
    GestorEquiposTheme {
        AccesoScreen(
            estado = AccesoUiState(sesionComprobada = true, error = "Correo o contraseña incorrectos."),
            onIniciarSesion = { _, _ -> },
            onRegistrarse = { _, _, _ -> },
            onRecuperarContrasena = {},
            onCambiarModo = {}
        )
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaAccesoRegistro() {
    GestorEquiposTheme {
        AccesoScreen(
            estado = AccesoUiState(sesionComprobada = true, modoRegistro = true),
            onIniciarSesion = { _, _ -> },
            onRegistrarse = { _, _, _ -> },
            onRecuperarContrasena = {},
            onCambiarModo = {}
        )
    }
}
