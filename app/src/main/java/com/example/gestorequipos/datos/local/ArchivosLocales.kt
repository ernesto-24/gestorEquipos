package com.example.gestorequipos.datos.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.gestorequipos.datos.repositorio.Resultado
import com.example.gestorequipos.modelo.AdjuntoNuevo
import com.example.gestorequipos.modelo.ArchivoDescargado
import com.example.gestorequipos.modelo.ArchivoParaAbrir
import com.example.gestorequipos.modelo.ReglasAdjuntos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

/**
 * Archivos del teléfono: lee el que el usuario elige en el selector del sistema y guarda en la
 * caché los que se descargan, para abrirlos con otra app mediante un FileProvider.
 */
class ArchivosLocales(private val context: Context) {

    /** Lee el archivo elegido; valida su tamaño antes de leerlo y nunca lee más de lo permitido. */
    suspend fun leer(uri: Uri, yaAgregados: List<AdjuntoNuevo>): Resultado<AdjuntoNuevo.Archivo> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                var nombre = "archivo"
                var tamano: Long? = null
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val columnaNombre = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            val columnaTamano = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (columnaNombre >= 0 && !cursor.isNull(columnaNombre)) {
                                nombre = cursor.getString(columnaNombre).ifBlank { "archivo" }
                            }
                            if (columnaTamano >= 0 && !cursor.isNull(columnaTamano)) tamano = cursor.getLong(columnaTamano)
                        }
                    }
                tamano?.let { informado ->
                    ReglasAdjuntos.validarArchivo(informado, yaAgregados)?.let { return@withContext Resultado.Error(it) }
                }
                val tipoMime = resolver.getType(uri) ?: "application/octet-stream"
                val bytes = resolver.openInputStream(uri)?.use { leerHasta(it, ReglasAdjuntos.MAXIMO_BYTES + 1) }
                    ?: return@withContext Resultado.Error("No se pudo leer el archivo")
                // El tamaño informado puede mentir (o faltar): se vuelve a validar con lo leído.
                ReglasAdjuntos.validarArchivo(bytes.size.toLong(), yaAgregados)?.let { return@withContext Resultado.Error(it) }
                Resultado.Exito(AdjuntoNuevo.Archivo(nombre, tipoMime, bytes))
            } catch (_: IOException) {
                Resultado.Error("No se pudo leer el archivo")
            } catch (_: SecurityException) {
                Resultado.Error("No se pudo leer el archivo")
            }
        }

    /** Guarda el archivo en cacheDir/adjuntos/<id>/ (si ya estaba, no lo reescribe) y devuelve su Uri compartible. */
    suspend fun guardarEnCache(archivoId: String, archivo: ArchivoDescargado): Uri = withContext(Dispatchers.IO) {
        val carpeta = File(context.cacheDir, "adjuntos/${ReglasAdjuntos.nombreSeguro(archivoId)}")
        carpeta.mkdirs()
        val destino = File(carpeta, ReglasAdjuntos.nombreSeguro(archivo.nombre))
        if (!destino.exists() || destino.length() != archivo.bytes.size.toLong()) {
            destino.writeBytes(archivo.bytes)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.archivos", destino)
    }

    /**
     * El archivo que ya se descargó antes (cacheDir/adjuntos/<id>/), o null si no está en la caché
     * (nunca se bajó, el sistema limpió la caché o quedó vacío).
     */
    suspend fun buscarEnCache(archivoId: String): ArchivoParaAbrir? = withContext(Dispatchers.IO) {
        val carpeta = File(context.cacheDir, "adjuntos/${ReglasAdjuntos.nombreSeguro(archivoId)}")
        val archivo = carpeta.listFiles()?.firstOrNull { it.isFile && it.length() > 0 } ?: return@withContext null
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.archivos", archivo)
        ArchivoParaAbrir(uri, context.contentResolver.getType(uri) ?: "application/octet-stream")
    }

    /** Lee como máximo [limite] bytes del flujo. */
    private fun leerHasta(entrada: java.io.InputStream, limite: Int): ByteArray {
        val salida = ByteArrayOutputStream()
        val bufer = ByteArray(64 * 1024)
        while (salida.size() < limite) {
            val leidos = entrada.read(bufer, 0, minOf(bufer.size, limite - salida.size()))
            if (leidos < 0) break
            salida.write(bufer, 0, leidos)
        }
        return salida.toByteArray()
    }
}
