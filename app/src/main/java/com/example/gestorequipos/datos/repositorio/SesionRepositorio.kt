package com.example.gestorequipos.datos.repositorio

import com.example.gestorequipos.datos.local.dao.UsuarioDao
import com.example.gestorequipos.datos.local.entidades.UsuarioEntity
import com.example.gestorequipos.datos.remoto.UsuariosNube
import com.example.gestorequipos.datos.remoto.nullSiFallaLaRed
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.TipoPlan
import com.example.gestorequipos.modelo.Usuario
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

/**
 * Inicio de sesión con Firebase Authentication. Es la única clase que conoce a [FirebaseAuth]:
 * el ViewModel y las pantallas solo reciben un [Usuario] y un [Resultado].
 *
 * Firebase guarda las cuentas y sus contraseñas, y recuerda la sesión en el teléfono.
 * El resto de datos del usuario (nombre, plan, avatar) está en la nube ([UsuariosNube]) con el
 * uid de Firebase como id, y Room guarda una copia para verlos sin internet.
 */
class SesionRepositorio(
    private val usuarioDao: UsuarioDao,
    private val auth: FirebaseAuth,
    private val usuariosNube: UsuariosNube
) {

    // Una sola escritura del usuario en la nube a la vez: al crear la cuenta, Firebase avisa del
    // inicio de sesión mientras todavía se está guardando el nombre.
    private val candadoNube = Mutex()

    /** Uids ya anotados en la nube desde que se abrió la app (para no repetirlo en cada pantalla). */
    private val anotados = ConcurrentHashMap.newKeySet<String>()

    /** Uid del usuario con la sesión abierta, o null. */
    val idUsuarioActual: String? get() = auth.currentUser?.uid

    /** Cuenta de Firebase con la sesión abierta. */
    private data class Cuenta(val uid: String, val correo: String, val nombre: String?)

    /** Emite la cuenta cada vez que se inicia o se cierra la sesión (null = sin sesión). */
    private fun observarCuenta(): Flow<Cuenta?> = callbackFlow {
        val oyente = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.let { Cuenta(it.uid, it.email.orEmpty().lowercase(), it.displayName) })
        }
        auth.addAuthStateListener(oyente)
        awaitClose { auth.removeAuthStateListener(oyente) }
    }

    /** Usuario con la sesión abierta, o null si nadie ha iniciado sesión. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val usuarioActual: Flow<Usuario?> = observarCuenta()
        .distinctUntilChanged { a, b -> a?.uid == b?.uid }
        .flatMapLatest { cuenta ->
            if (cuenta == null) {
                flowOf(null)
            } else {
                channelFlow {
                    // Primero un usuario local, para mostrar algo aunque no haya internet;
                    // después se trae de la nube su nombre, plan y avatar.
                    asegurarUsuarioLocal(cuenta.uid, cuenta.correo, cuenta.nombre)
                    if (cuenta.uid !in anotados) launch { anotarEnNube(cuenta) }
                    usuarioDao.observarPorId(cuenta.uid).collect { send(it?.aModelo()) }
                }
            }
        }

    suspend fun iniciarSesion(correo: String, contrasena: String): Resultado<Unit> {
        val correoLimpio = correo.trim().lowercase()
        validar(correoLimpio, contrasena)?.let { return Resultado.Error(it) }
        return llamar { auth.signInWithEmailAndPassword(correoLimpio, contrasena).await() }
    }

    suspend fun registrarse(nombre: String, correo: String, contrasena: String): Resultado<Unit> {
        val correoLimpio = correo.trim().lowercase()
        if (nombre.isBlank()) return Resultado.Error("Escribe tu nombre")
        validar(correoLimpio, contrasena)?.let { return Resultado.Error(it) }
        return llamar {
            val cuenta = auth.createUserWithEmailAndPassword(correoLimpio, contrasena).await().user
            // El nombre se guarda también en Firebase, por si la nube no responde ahora.
            cuenta?.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(nombre.trim()).build())?.await()
            val uid = cuenta?.uid ?: return@llamar
            asegurarUsuarioLocal(uid, correoLimpio, nombre.trim())
            usuarioDao.actualizarNombre(uid, nombre.trim())
            // Si la nube no responde, la cuenta igual queda creada: se anota la próxima vez que haya internet.
            nullSiFallaLaRed {
                candadoNube.withLock {
                    usuariosNube.registrarConNombre(uid, correoLimpio, nombre.trim())?.let { usuarioDao.guardar(it.aEntidad()) }
                }
                anotados += uid
            }
        }
    }

    suspend fun enviarCorreoDeRecuperacion(correo: String): Resultado<Unit> {
        val correoLimpio = correo.trim().lowercase()
        if (!CORREO_VALIDO.matches(correoLimpio)) {
            return Resultado.Error("Escribe tu correo para enviarte el enlace de recuperación")
        }
        return llamar { auth.sendPasswordResetEmail(correoLimpio).await() }
    }

    fun cerrarSesion() = auth.signOut()

    /**
     * Borra la cuenta de Firebase del usuario y cierra la sesión. Los datos locales (Room) y el
     * historial en la nube no se tocan. Firebase solo deja borrar una cuenta con un inicio de
     * sesión reciente, por eso primero se vuelve a comprobar la contraseña.
     */
    suspend fun eliminarCuenta(contrasena: String): Resultado<Unit> {
        if (contrasena.isBlank()) return Resultado.Error("Escribe tu contraseña para confirmar")
        val cuenta = auth.currentUser ?: return Resultado.Error("No hay ninguna sesión abierta")
        val correo = cuenta.email ?: return Resultado.Error("Esta cuenta no tiene correo")
        return llamar {
            try {
                cuenta.reauthenticate(EmailAuthProvider.getCredential(correo, contrasena)).await()
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                throw ContrasenaIncorrecta()
            }
            cuenta.delete().await()
            auth.signOut()
        }
    }

    /** La contraseña escrita para confirmar una acción no es la de la cuenta. */
    private class ContrasenaIncorrecta : Exception()

    /** Premium simulado (sin pago): se guarda en la nube y en Room. Sin internet lanza una excepción. */
    suspend fun mejorarAPremium() {
        val uid = idUsuarioActual ?: return
        usuariosNube.cambiarPlan(uid, TipoPlan.PREMIUM)
        usuarioDao.actualizarPlan(uid, TipoPlan.PREMIUM)
    }

    /** Anota al usuario en la nube y copia a Room lo que hay allí. Sin internet no hace nada. */
    private suspend fun anotarEnNube(cuenta: Cuenta) {
        // Sin internet se intenta otra vez la próxima vez que una pantalla observe al usuario.
        nullSiFallaLaRed {
            candadoNube.withLock {
                val nombre = cuenta.nombre?.takeIf { it.isNotBlank() } ?: cuenta.correo.substringBefore('@')
                usuariosNube.registrar(cuenta.uid, cuenta.correo, nombre)?.let { usuarioDao.guardar(it.aEntidad()) }
            }
            anotados += cuenta.uid
        }
    }

    private suspend fun asegurarUsuarioLocal(uid: String, correo: String, nombre: String?) {
        usuarioDao.insertarSiNoExiste(
            UsuarioEntity(
                id = uid,
                nombre = nombre?.takeIf { it.isNotBlank() } ?: correo.substringBefore('@'),
                correo = correo,
                plan = TipoPlan.GRATIS,
                estiloAvatar = EstiloAvatar.ADVENTURER
            )
        )
    }

    /** Ejecuta la llamada a Firebase y traduce cualquier excepción a un [Resultado.Error]. */
    private suspend fun llamar(bloque: suspend () -> Unit): Resultado<Unit> = try {
        bloque()
        Resultado.Exito(Unit)
    } catch (e: CancellationException) {
        throw e // la cancelación no es un error: debe propagarse
    } catch (e: Exception) {
        Resultado.Error(traducir(e))
    }

    companion object {
        const val LARGO_MINIMO = 6
        private val CORREO_VALIDO = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

        /** Validación en el teléfono: ahorra una llamada a Firebase cuando el dato es obviamente malo. */
        fun validar(correo: String, contrasena: String): String? = when {
            !CORREO_VALIDO.matches(correo) -> "Escribe un correo válido"
            contrasena.length < LARGO_MINIMO -> "La contraseña debe tener al menos $LARGO_MINIMO caracteres"
            else -> null
        }

        /**
         * Mensaje en español para cada error de Firebase. Correo inexistente y contraseña incorrecta
         * dan el mismo mensaje a propósito: no se revela si un correo está registrado.
         */
        fun traducir(e: Exception): String = when (e) {
            is ContrasenaIncorrecta -> "La contraseña no es correcta."
            is FirebaseAuthRecentLoginRequiredException -> "Por seguridad, cierra sesión, vuelve a entrar e inténtalo de nuevo."
            is FirebaseAuthWeakPasswordException -> "La contraseña es muy débil. Usa al menos $LARGO_MINIMO caracteres."
            is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo."
            is FirebaseAuthInvalidUserException,
            is FirebaseAuthInvalidCredentialsException -> "Correo o contraseña incorrectos."
            is FirebaseNetworkException -> "No hay conexión a internet. Revisa tu red e inténtalo de nuevo."
            is FirebaseTooManyRequestsException -> "Demasiados intentos. Espera unos minutos e inténtalo de nuevo."
            else -> "No se pudo completar la operación. Inténtalo de nuevo."
        }
    }
}
