package com.example.gestorequipos.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.modelo.TipoPlan
import com.example.gestorequipos.ui.AvisoDeError
import com.example.gestorequipos.ui.BarraSuperior
import com.example.gestorequipos.ui.Cargando
import com.example.gestorequipos.ui.Espaciado
import com.example.gestorequipos.ui.Tarjeta
import com.example.gestorequipos.ui.colorDeTarjeta
import com.example.gestorequipos.ui.VistaPreviaClaroOscuro
import com.example.gestorequipos.ui.theme.GestorEquiposTheme
import com.example.gestorequipos.ui.viewmodel.PremiumUiState

@Composable
fun PremiumScreen(
    estado: PremiumUiState,
    onMejorarAPremium: () -> Unit,
    onVolver: () -> Unit,
    onLimpiarError: () -> Unit
) {
    val yaEsPremium = estado.usuario?.plan == TipoPlan.PREMIUM
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Premium", onVolver = onVolver) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { espacioInterno ->
        if (estado.cargando) {
            Cargando(Modifier.padding(espacioInterno))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterno)
                .verticalScroll(rememberScrollState())
                .padding(Espaciado.pantalla),
            verticalArrangement = Arrangement.spacedBy(Espaciado.pantalla)
        ) {
            Text("Compara los planes", style = MaterialTheme.typography.headlineSmall)
            Row(
                modifier = Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Espaciado.entreElementos)
            ) {
                TarjetaPlan(
                    TipoPlan.GRATIS,
                    destacado = false,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                TarjetaPlan(
                    TipoPlan.PREMIUM,
                    destacado = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            if (yaEsPremium) {
                Text(
                    text = "Ya tienes el plan Premium.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Button(
                    onClick = onMejorarAPremium,
                    enabled = !estado.cargando,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Mejorar a Premium")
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

@Composable
private fun TarjetaPlan(plan: TipoPlan, destacado: Boolean, modifier: Modifier = Modifier) {
    val colores = if (destacado) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors(containerColor = colorDeTarjeta())
    }
    Tarjeta(modifier = modifier, colores = colores) {
        Column(
            modifier = Modifier.padding(Espaciado.pantalla),
            verticalArrangement = Arrangement.spacedBy(Espaciado.pequeno)
        ) {
            Text(
                text = plan.name.lowercase().replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Proyectos máximos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(plan.maxProyectos?.toString() ?: "Ilimitados", fontWeight = FontWeight.Bold)
            Text(
                text = "Anuncios",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(if (plan.conAnuncios) "Sí" else "No", fontWeight = FontWeight.Bold)
        }
    }
}

@VistaPreviaClaroOscuro
@Composable
private fun VistaPreviaPremiumScreen() {
    GestorEquiposTheme {
        PremiumScreen(
            estado = PremiumUiState(usuario = DatosEjemplo.usuarioActual, cargando = false),
            onMejorarAPremium = {},
            onVolver = {},
            onLimpiarError = {}
        )
    }
}
