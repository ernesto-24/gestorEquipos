package com.example.gestorequipos.modelo

import android.net.Uri

/** Un archivo ya guardado en el teléfono, listo para abrirlo con otra app. */
data class ArchivoParaAbrir(val uri: Uri, val tipoMime: String)
