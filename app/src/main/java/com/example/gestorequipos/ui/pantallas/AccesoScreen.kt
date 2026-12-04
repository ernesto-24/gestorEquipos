package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.ui.CampoDeTexto
import com.example.gestorequipos.ui.ColorRojo
import com.example.gestorequipos.ui.theme.GestorEquiposTheme
import com.example.gestorequipos.ui.viewmodel.AccesoUiState

@Composable
fun AccesoScreen(
    estado: AccesoUiState,
    onIniciarSesion: (correo: String, contrasena: String) -> Unit,
    onRegistrarse: (nombre: String, correo: String, contrasena: String) -> Unit,
    onCambiarModo: () -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }

    Scaffold { espacioInterno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterno)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Gestor de Equipos", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (estado.modoRegistro) {
                    CampoDeTexto("Nombre", nombre, onCambiar = { nombre = it })
                }
                CampoDeTexto("Correo", correo, onCambiar = { correo = it })
                CampoDeTexto("Contraseña", contrasena, onCambiar = { contrasena = it }, esContrasena = true)
            }
            if (estado.error != null) {
                Spacer(Modifier.height(12.dp))
                Text(estado.error, color = ColorRojo, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    if (estado.modoRegistro) onRegistrarse(nombre, correo, contrasena)
                    else onIniciarSesion(correo, contrasena)
                },
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (estado.cargando) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (estado.modoRegistro) "Registrarse" else "Iniciar sesión")
                }
            }
            TextButton(onClick = onCambiarModo) {
                Text(if (estado.modoRegistro) "¿Ya tienes cuenta? Inicia sesión" else "¿No tienes cuenta? Regístrate")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun VistaPreviaAccesoScreen() {
    GestorEquiposTheme {
        AccesoScreen(
            estado = AccesoUiState(sesionComprobada = true, error = "Correo o contraseña incorrectos"),
            onIniciarSesion = { _, _ -> },
            onRegistrarse = { _, _, _ -> },
            onCambiarModo = {}
        )
    }
}
