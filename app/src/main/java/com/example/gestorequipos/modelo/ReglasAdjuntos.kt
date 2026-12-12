package com.example.gestorequipos.modelo

import java.net.URI
import java.net.URISyntaxException

/** Reglas de los adjuntos de una entrega (sin nada de Android, para poder probarlas). */
object ReglasAdjuntos {

    /** Máximo de una entrega: 5 MB entre todos sus archivos (≈7 MB en Base64 hacia la nube). */
    const val MAXIMO_BYTES = 5 * 1024 * 1024

    private const val LARGO_MAXIMO_NOMBRE = 100

    /** null si el archivo de [tamano] bytes cabe junto a [yaAgregados]; si no, el mensaje de error. */
    fun validarArchivo(tamano: Long, yaAgregados: List<AdjuntoNuevo>): String? {
        if (tamano == 0L) return "El archivo está vacío"
        if (tamano > MAXIMO_BYTES) return "El archivo pesa ${formatoTamano(tamano)}: el máximo es 5 MB"
        val yaSuman = yaAgregados.filterIsInstance<AdjuntoNuevo.Archivo>().sumOf { it.tamano.toLong() }
        if (yaSuman + tamano > MAXIMO_BYTES) return "Los archivos de una entrega suman como máximo 5 MB"
        return null
    }

    /**
     * La URL lista para guardar ("github.com/equipo" → "https://github.com/equipo"), o null si no es
     * un enlace http/https con un dominio válido.
     */
    fun normalizarEnlace(texto: String): String? {
        val recortado = texto.trim()
        if (recortado.isEmpty() || recortado.any { it.isWhitespace() }) return null
        val conEsquema = if (recortado.startsWith("http://", ignoreCase = true) ||
            recortado.startsWith("https://", ignoreCase = true)
        ) recortado else "https://$recortado"
        val uri = try {
            URI(conEsquema)
        } catch (_: URISyntaxException) {
            return null
        }
        val esquema = uri.scheme?.lowercase()
        val host = uri.host ?: return null
        if (esquema != "http" && esquema != "https") return null
        if ('.' !in host) return null
        return conEsquema
    }

    /** "850 B", "12 KB", "1,2 MB" (base 1024). */
    fun formatoTamano(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> {
            val decimas = Math.round(bytes * 10.0 / (1024 * 1024))
            "${decimas / 10},${decimas % 10} MB"
        }
    }

    /** Nombre apto para un archivo en la caché: sin barras ni caracteres de control, de 100 caracteres como máximo. */
    fun nombreSeguro(nombre: String): String {
        val limpio = nombre.filterNot { it == '/' || it == '\\' || it.isISOControl() }.trim()
        if (limpio.isEmpty()) return "archivo"
        if (limpio.length <= LARGO_MAXIMO_NOMBRE) return limpio
        val punto = limpio.lastIndexOf('.')
        val extension = if (punto > 0 && limpio.length - punto <= 10) limpio.substring(punto) else ""
        return limpio.take(LARGO_MAXIMO_NOMBRE - extension.length).trimEnd() + extension
    }
}
