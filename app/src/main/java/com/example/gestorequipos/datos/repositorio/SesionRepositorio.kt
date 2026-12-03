package com.example.gestorequipos.datos.repositorio

import com.example.gestorequipos.datos.local.Contrasenas
import com.example.gestorequipos.datos.local.dao.UsuarioDao
import com.example.gestorequipos.datos.local.entidades.UsuarioEntity
import com.example.gestorequipos.datos.sesion.GestorSesion
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.TipoPlan
import com.example.gestorequipos.modelo.Usuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

/** Login local: los usuarios y sus contraseñas cifradas viven en Room. */
class SesionRepositorio(
    private val usuarioDao: UsuarioDao,
    private val gestorSesion: GestorSesion
) {

    /** Usuario con la sesión abierta, o null si nadie ha iniciado sesión. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val usuarioActual: Flow<Usuario?> = gestorSesion.usuarioId.flatMapLatest { id ->
        if (id == null) flowOf(null) else usuarioDao.observarPorId(id).map { it?.aModelo() }
    }

    suspend fun iniciarSesion(correo: String, contrasena: String): Resultado<Usuario> {
        val usuario = usuarioDao.buscarPorCorreo(correo.trim().lowercase())
        if (usuario == null || !Contrasenas.coincide(contrasena, usuario.sal, usuario.contrasenaHash)) {
            return Resultado.Error("Correo o contraseña incorrectos")
        }
        gestorSesion.guardar(usuario.id)
        return Resultado.Exito(usuario.aModelo())
    }

    suspend fun registrarse(nombre: String, correo: String, contrasena: String): Resultado<Usuario> {
        val correoLimpio = correo.trim().lowercase()
        when {
            nombre.isBlank() -> return Resultado.Error("Escribe tu nombre")
            !CORREO_VALIDO.matches(correoLimpio) -> return Resultado.Error("El correo no es válido")
            contrasena.length < LARGO_MINIMO -> return Resultado.Error("La contraseña debe tener al menos $LARGO_MINIMO caracteres")
            usuarioDao.buscarPorCorreo(correoLimpio) != null -> return Resultado.Error("Ese correo ya está registrado")
        }
        val sal = Contrasenas.nuevaSal()
        val nuevo = UsuarioEntity(
            id = UUID.randomUUID().toString(),
            nombre = nombre.trim(),
            correo = correoLimpio,
            contrasenaHash = Contrasenas.hash(contrasena, sal),
            sal = sal,
            plan = TipoPlan.GRATIS,
            estiloAvatar = EstiloAvatar.ADVENTURER
        )
        usuarioDao.insertar(nuevo)
        gestorSesion.guardar(nuevo.id)
        return Resultado.Exito(nuevo.aModelo())
    }

    suspend fun cerrarSesion() = gestorSesion.borrar()

    suspend fun mejorarAPremium() {
        val id = gestorSesion.usuarioId.first() ?: return
        usuarioDao.actualizarPlan(id, TipoPlan.PREMIUM)
    }

    companion object {
        const val LARGO_MINIMO = 8
        private val CORREO_VALIDO = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}
