package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.modelo.Ciclo
import com.example.gestorequipos.modelo.Entrega
import com.example.gestorequipos.modelo.InformeContribucion
import com.example.gestorequipos.modelo.Tarea
import com.example.gestorequipos.ui.AvatarUsuario
import com.example.gestorequipos.ui.AvisoDeError
import com.example.gestorequipos.ui.BarraSuperior
import com.example.gestorequipos.ui.Cargando
import com.example.gestorequipos.ui.ColorGris
import com.example.gestorequipos.ui.ColorRojo
import com.example.gestorequipos.ui.ColorVerde
import com.example.gestorequipos.ui.Espaciado
import com.example.gestorequipos.ui.EstadoVacio
import com.example.gestorequipos.ui.Etiqueta
import com.example.gestorequipos.ui.Tarjeta
import com.example.gestorequipos.ui.TituloSeccion
import com.example.gestorequipos.ui.VistaPreviaClaroOscuro
import com.example.gestorequipos.ui.formatoFechaHora
import com.example.gestorequipos.ui.theme.GestorEquiposTheme
import com.example.gestorequipos.ui.viewmodel.CierreCicloUiState

@Composable
fun CierreCicloScreen(
    estado: CierreCicloUiState,
    onCerrarCiclo: (cicloId: String) -> Unit,
    onVolverAlProyecto: () -> Unit,
    onLimpiarError: () -> Unit
) {
    val proyecto = estado.proyecto
    val ciclo = proyecto?.ciclos?.lastOrNull()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Cierre del ciclo", onVolver = onVolverAlProyecto) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { espacioInterno ->
        if (estado.cargando) {
            Cargando(Modifier.padding(espacioInterno))
            return@Scaffold
        }
        if (ciclo == null) {
            EstadoVacio(
                icono = Icons.Default.Warning,
                titulo = "Este proyecto no tiene ciclos",
                modifier = Modifier.padding(espacioInterno)
            )
            return@Scaffold
        }
        val entregasOrdenadas = ciclo.tareas
            .flatMap { tarea -> tarea.entregas.map { entrega -> tarea to entrega } }
            .sortedBy { (_, entrega) -> entrega.fecha }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterno),
            contentPadding = PaddingValues(Espaciado.pantalla),
            verticalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)
        ) {
            item {
                TarjetaMetaDelCiclo(ciclo, puedeCerrar = estado.puedeCerrar, onCerrarCiclo = { onCerrarCiclo(ciclo.id) })
            }
            item { TituloSeccion("Línea de tiempo") }
            if (entregasOrdenadas.isEmpty()) {
                item {
                    EstadoVacio(
                        icono = Icons.Default.DateRange,
                        titulo = "No hubo entregas en este ciclo"
                    )
                }
            }
            itemsIndexed(entregasOrdenadas) { indice, (tarea, entrega) ->
                ElementoLineaDeTiempo(
                    tarea = tarea,
                    entrega = entrega,
                    esElUltimo = indice == entregasOrdenadas.lastIndex
                )
            }
            item { TituloSeccion("Informe de contribución") }
            items(estado.informe) { contribucion ->
                TarjetaContribucion(contribucion, mostrarRecompensas = proyecto.recompensasActivas)
            }
            item {
                Button(onClick = onVolverAlProyecto, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver al proyecto")
                }
            }
        }
    }

    AvisoDeError(
        error = estado.error,
        snackbarHostState = snackbarHostState,
        onLimpiar = onLimpiarError
    )
}

/** Meta y estado del ciclo. Solo su coordinador ([puedeCerrar]) ve "Confirmar cierre". */
@Composable
private fun TarjetaMetaDelCiclo(ciclo: Ciclo, puedeCerrar: Boolean, onCerrarCiclo: () -> Unit) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Espaciado.pantalla), verticalArrangement = Arrangement.spacedBy(Espaciado.pequeno)) {
            Text("Meta del ciclo", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(ciclo.meta, style = MaterialTheme.typography.titleMedium)
            when {
                !ciclo.cerrado -> {
                    Etiqueta("Ciclo abierto", ColorGris)
                    Text(
                        "Al cerrarlo, la meta se cumple si todas las tareas están hechas.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (puedeCerrar) {
                        OutlinedButton(onClick = onCerrarCiclo) { Text("Confirmar cierre") }
                    } else {
                        Text(
                            "Solo el coordinador (${ciclo.coordinador.nombre}) puede cerrar el ciclo.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                ciclo.metaCumplida -> Etiqueta("Meta cumplida", ColorVerde)
                else -> Etiqueta("Meta no cumplida", ColorRojo)
            }
        }
    }
}

@Composable
private fun ElementoLineaDeTiempo(tarea: Tarea, entrega: Entrega, esElUltimo: Boolean) {
    val llegoATiempo = entrega.fecha.toLocalDate() <= tarea.fechaLimite

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        MarcadorLineaDeTiempo(mostrarLinea = !esElUltimo)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = entrega.fecha.format(formatoFechaHora),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarUsuario(entrega.autor, tamano = 24.dp)
                Text(
                    text = entrega.autor.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = Espaciado.pequeno)
                )
            }
            Text(tarea.titulo, style = MaterialTheme.typography.bodyMedium)
            if (llegoATiempo) {
                Etiqueta("A tiempo", ColorVerde)
            } else {
                Etiqueta("Tarde", ColorRojo)
            }
        }
    }
}

@Composable
private fun MarcadorLineaDeTiempo(mostrarLinea: Boolean) {
    Column(
        modifier = Modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )
        if (mostrarLinea) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.outline)
            )
        }
    }
}

@Composable
private fun TarjetaContribucion(contribucion: InformeContribucion, mostrarRecompensas: Boolean) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Espaciado.pantalla), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarUsuario(contribucion.usuario, tamano = 40.dp)
                Text(
                    text = contribucion.usuario.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
            Text("Tareas hechas: ${contribucion.tareasHechas}", style = MaterialTheme.typography.bodyMedium)
            Text("A tiempo: ${contribucion.porcentajeATiempo.toInt()}%", style = MaterialTheme.typography.bodyMedium)
            if (mostrarRecompensas) {
                Text("Puntos: ${contribucion.puntos ?: 0}", style = MaterialTheme.typography.bodyMedium)
                Text("Racha: ${contribucion.racha ?: 0}", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaCierreCicloScreen() {
    GestorEquiposTheme {
        CierreCicloScreen(
            estado = CierreCicloUiState(
                proyecto = DatosEjemplo.proyectoReciclaje,
                informe = DatosEjemplo.informeReciclaje,
                usuario = DatosEjemplo.bruno,
                cargando = false
            ),
            onCerrarCiclo = {},
            onVolverAlProyecto = {},
            onLimpiarError = {}
        )
    }
}
