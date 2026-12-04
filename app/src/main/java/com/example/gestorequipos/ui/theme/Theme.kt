package com.example.gestorequipos.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val EsquemaOscuro = darkColorScheme(
    primary = VerdeAzulado80,
    onPrimary = SobreVerdeAzulado80,
    primaryContainer = ContenedorVerdeAzulado80,
    onPrimaryContainer = SobreContenedorVerdeAzulado80,
    secondary = Pizarra80,
    onSecondary = SobrePizarra80,
    secondaryContainer = ContenedorPizarra80,
    onSecondaryContainer = SobreContenedorPizarra80,
    tertiary = Azul80,
    onTertiary = SobreAzul80,
    tertiaryContainer = ContenedorAzul80,
    onTertiaryContainer = SobreContenedorAzul80,
    background = FondoOscuro,
    onBackground = SobreFondoOscuro,
    surface = FondoOscuro,
    onSurface = SobreFondoOscuro,
    surfaceVariant = VarianteSuperficieOscura,
    onSurfaceVariant = SobreVarianteSuperficieOscura,
    outline = ContornoOscuro,
    outlineVariant = VarianteSuperficieOscura,
    surfaceTint = VerdeAzulado80,
    inversePrimary = VerdeAzulado40,
    surfaceContainerLowest = ContenedorSuperficieMasBajoOscuro,
    surfaceContainerLow = ContenedorSuperficieBajoOscuro,
    surfaceContainer = ContenedorSuperficieOscuro,
    surfaceContainerHigh = ContenedorSuperficieAltoOscuro,
    surfaceContainerHighest = ContenedorSuperficieMasAltoOscuro
)

private val EsquemaClaro = lightColorScheme(
    primary = VerdeAzulado40,
    onPrimary = SobreVerdeAzulado40,
    primaryContainer = ContenedorVerdeAzulado40,
    onPrimaryContainer = SobreContenedorVerdeAzulado40,
    secondary = Pizarra40,
    onSecondary = Color.White,
    secondaryContainer = ContenedorPizarra40,
    onSecondaryContainer = SobreContenedorPizarra40,
    tertiary = Azul40,
    onTertiary = Color.White,
    tertiaryContainer = ContenedorAzul40,
    onTertiaryContainer = SobreContenedorAzul40,
    background = FondoClaro,
    onBackground = SobreFondoClaro,
    surface = FondoClaro,
    onSurface = SobreFondoClaro,
    surfaceVariant = VarianteSuperficieClara,
    onSurfaceVariant = SobreVarianteSuperficieClara,
    outline = ContornoClaro,
    outlineVariant = ContornoVarianteClaro,
    surfaceTint = VerdeAzulado40,
    inversePrimary = VerdeAzulado80,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = ContenedorSuperficieBajoClaro,
    surfaceContainer = ContenedorSuperficieClaro,
    surfaceContainerHigh = ContenedorSuperficieAltoClaro,
    surfaceContainerHighest = ContenedorSuperficieMasAltoClaro
)

/** Formas redondeadas: las tarjetas usan `medium`, los botones y campos `small`/`large`. */
val Formas = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * [colorDinamico] queda desactivado por defecto: el color dinámico de Android 12+ reemplaza
 * la paleta de la app por los colores del fondo de pantalla del usuario y el verde azulado
 * de marca (barra, botones, avatares) dejaría de verse igual en todos los teléfonos.
 * Se puede activar pasando `colorDinamico = true`.
 */
@Composable
fun GestorEquiposTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorDinamico: Boolean = false,
    content: @Composable () -> Unit
) {
    val esquema = when {
        colorDinamico && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val contexto = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(contexto) else dynamicLightColorScheme(contexto)
        }

        darkTheme -> EsquemaOscuro
        else -> EsquemaClaro
    }

    MaterialTheme(
        colorScheme = esquema,
        typography = Typography,
        shapes = Formas,
        content = content
    )
}
