package com.example.gestorequipos.ui

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

/** Muestra la `@Preview` en tema claro y en tema oscuro a la vez. */
@Preview(name = "Claro", showBackground = true)
@Preview(name = "Oscuro", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class VistaPreviaClaroOscuro
