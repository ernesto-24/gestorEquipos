package com.example.gestorequipos.datos.remoto

import androidx.annotation.Keep
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.TipoPlan
import com.google.gson.annotations.SerializedName

/** Una fila de la tabla `usuarios` de la nube. */
@Keep
data class UsuarioRemoto(
    val id: String,
    val nombre: String,
    val correo: String,
    /** Nombre del enum [TipoPlan]. */
    val plan: String,
    /** Nombre del enum [EstiloAvatar]. */
    @SerializedName("estilo_avatar") val estiloAvatar: String
)

/**
 * Usuarios en la nube: así los demás pueden encontrarte por correo para agregarte a un proyecto,
 * y tu plan y tu avatar son los mismos en cualquier teléfono. El id es el uid de Firebase.
 */
class UsuariosNube(private val nube: BaseDatosNube) {

    /**
     * Anota al usuario en la nube si todavía no está (no cambia su nombre, plan ni avatar)
     * y devuelve cómo quedó guardado.
     */
    suspend fun registrar(id: String, correo: String, nombre: String): UsuarioRemoto? {
        nube.ejecutar(
            // Si la cuenta se borró y se volvió a crear con el mismo correo, el uid es otro.
            Sentencia("DELETE FROM usuarios WHERE correo = ? AND id <> ?", correo, id),
            Sentencia(
                "INSERT INTO usuarios (id, nombre, correo) VALUES (?, ?, ?) " +
                    "ON CONFLICT (id) DO UPDATE SET correo = excluded.correo",
                id, nombre, correo
            )
        )
        return buscar(id)
    }

    /** Como [registrar], pero también guarda el nombre (al crear la cuenta). */
    suspend fun registrarConNombre(id: String, correo: String, nombre: String): UsuarioRemoto? {
        nube.ejecutar(
            Sentencia("DELETE FROM usuarios WHERE correo = ? AND id <> ?", correo, id),
            Sentencia(
                "INSERT INTO usuarios (id, nombre, correo) VALUES (?, ?, ?) " +
                    "ON CONFLICT (id) DO UPDATE SET nombre = excluded.nombre, correo = excluded.correo",
                id, nombre, correo
            )
        )
        return buscar(id)
    }

    suspend fun buscar(id: String): UsuarioRemoto? =
        nube.consultar<UsuarioRemoto>("SELECT $COLUMNAS FROM usuarios WHERE id = ?", id).firstOrNull()

    /**
     * Usuarios cuyo nombre o correo contiene [texto] y que todavía no son miembros del proyecto
     * (como "agregar amigos"). Ordenados por nombre, como mucho 20.
     */
    suspend fun buscar(texto: String, proyectoId: String): List<UsuarioRemoto> {
        val patron = patronLike(texto)
        return nube.consultar<UsuarioRemoto>(
            "SELECT $COLUMNAS FROM usuarios " +
                "WHERE (nombre LIKE ? ESCAPE '\\' OR correo LIKE ? ESCAPE '\\') " +
                "AND id NOT IN (SELECT usuario_id FROM miembros WHERE proyecto_id = ?) " +
                "ORDER BY nombre COLLATE NOCASE LIMIT 20",
            patron, patron, proyectoId
        )
    }

    suspend fun cambiarPlan(id: String, plan: TipoPlan) =
        nube.ejecutar("UPDATE usuarios SET plan = ? WHERE id = ?", plan, id)

    suspend fun cambiarEstiloAvatar(id: String, estilo: EstiloAvatar) =
        nube.ejecutar("UPDATE usuarios SET estilo_avatar = ? WHERE id = ?", estilo, id)

    companion object {
        const val COLUMNAS = "id, nombre, correo, plan, estilo_avatar"

        /**
         * Patrón de LIKE que busca [texto] en cualquier parte: recorta espacios y escapa
         * `\`, `%` y `_` (con `ESCAPE '\'`), así buscar "50%" no trae a todos.
         */
        fun patronLike(texto: String): String {
            val escapado = texto.trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
            return "%$escapado%"
        }
    }
}
