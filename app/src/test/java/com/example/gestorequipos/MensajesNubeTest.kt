package com.example.gestorequipos

import com.example.gestorequipos.datos.repositorio.MENSAJE_ERROR_NUBE
import com.example.gestorequipos.datos.repositorio.MENSAJE_NUBE_EN_PAUSA
import com.example.gestorequipos.datos.repositorio.mensajeDeErrorNube
import org.junit.Assert.assertEquals
import org.junit.Test

/** Mensajes que se muestran cuando la nube responde con un error HTTP. */
class MensajesNubeTest {

    private val cuerpoDePausa = """{"errors":[{"status":"500","code":"sqlite_error","title":"SQLiteCloudError","detail":"Your free node has been paused due to inactivity. To resume usage, please restart your node from your dashboard: https://dashboard.sqlitecloud.io","meta":{"errorCode":"10010","externalErrorCode":"0","offsetCode":-1}}]}"""

    @Test
    fun laNubeEnPausaTieneSuPropioMensaje() {
        assertEquals(MENSAJE_NUBE_EN_PAUSA, mensajeDeErrorNube(cuerpoDePausa))
    }

    @Test
    fun noImportanLasMayusculas() {
        assertEquals(MENSAJE_NUBE_EN_PAUSA, mensajeDeErrorNube("PAUSED"))
    }

    @Test
    fun cualquierOtroErrorEsElGenerico() {
        assertEquals(MENSAJE_ERROR_NUBE, mensajeDeErrorNube(null))
        assertEquals(MENSAJE_ERROR_NUBE, mensajeDeErrorNube(""))
        assertEquals(
            MENSAJE_ERROR_NUBE,
            mensajeDeErrorNube("""{"errors":[{"status":"400","detail":"no such table: x"}]}""")
        )
    }
}
