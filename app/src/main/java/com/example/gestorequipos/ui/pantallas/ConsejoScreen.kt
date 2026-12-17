package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.ui.BarraSuperior
import com.example.gestorequipos.ui.viewmodel.ConsejoUiState

/**
 * Pantalla del molde de Retrofit. No conoce al ViewModel: recibe el [estado] y
 * avisa con [onOtroConsejo] cuando se toca el botón.
 */
@Composable
fun ConsejoScreen(
    estado: ConsejoUiState,
    onOtroConsejo: () -> Unit,
    onVolver: () -> Unit
) {
    Scaffold(
        topBar = { BarraSuperior(titulo = "Práctica: API", onVolver = onVolver) }
    ) { espacioInterno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterno)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            // Mientras espera la respuesta se ve la ruedita.
            if (estado.cargando) {
                CircularProgressIndicator()
            }

            // Si hubo error, se muestra en rojo.
            estado.error?.let { mensaje ->
                Text(mensaje, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }

            // Si ya llegó un consejo, se muestra.
            estado.consejo?.let { consejo ->
                Text("Consejo #${consejo.id}", style = MaterialTheme.typography.labelLarge)
                Text(
                    "\"${consejo.texto}\"",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
            }

            // Mientras carga, el botón se desactiva para no pedir dos veces.
            Button(onClick = onOtroConsejo, enabled = !estado.cargando) {
                Text("Otro consejo")
            }
        }
    }
}
