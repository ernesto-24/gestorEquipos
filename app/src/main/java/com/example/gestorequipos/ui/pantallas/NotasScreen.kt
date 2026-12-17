package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.modelo.Nota
import com.example.gestorequipos.ui.BarraSuperior
import java.text.DateFormat
import java.util.Date

/** Pantalla del molde de Room: escribir una nota, agregarla y verla en la lista. */
@Composable
fun NotasScreen(
    notas: List<Nota>,
    onAgregar: (String) -> Unit,
    onBorrar: (Nota) -> Unit,
    onVolver: () -> Unit
) {
    // Lo que se está escribiendo. rememberSaveable lo conserva si se gira el celular.
    var texto by rememberSaveable { mutableStateOf("") }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Práctica: Room", onVolver = onVolver) }
    ) { espacioInterno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterno)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Fila de arriba: campo de texto + botón Agregar.
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    label = { Text("Nueva nota") },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onAgregar(texto)
                        texto = "" // limpiamos el campo después de agregar
                    },
                    enabled = texto.isNotBlank(),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text("Agregar")
                }
            }

            if (notas.isEmpty()) {
                Text("Todavía no hay notas.", style = MaterialTheme.typography.bodyMedium)
            }

            // Lista de notas. key = id ayuda a Compose a saber qué fila cambió.
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(notas, key = { it.id }) { nota ->
                    FilaNota(nota = nota, onBorrar = { onBorrar(nota) })
                }
            }
        }
    }
}

/** Una nota: su texto, su fecha y el botón de borrar. */
@Composable
private fun FilaNota(nota: Nota, onBorrar: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(nota.texto, style = MaterialTheme.typography.bodyLarge)
                Text(
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(nota.creadaEn)),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onBorrar) {
                Icon(Icons.Default.Delete, contentDescription = "Borrar nota")
            }
        }
    }
}
