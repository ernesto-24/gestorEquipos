package com.example.gestorequipos.datos.local

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Cifrado de contraseñas para el login local: nunca se guarda la contraseña,
 * solo SHA-256(sal + contraseña) y una sal aleatoria distinta para cada usuario.
 */
object Contrasenas {

    fun nuevaSal(): String {
        val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return bytes.aHex()
    }

    fun hash(contrasena: String, sal: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest((sal + contrasena).toByteArray(Charsets.UTF_8))
            .aHex()

    fun coincide(contrasena: String, sal: String, hashGuardado: String): Boolean =
        MessageDigest.isEqual(hash(contrasena, sal).toByteArray(), hashGuardado.toByteArray())

    private fun ByteArray.aHex(): String = joinToString("") { "%02x".format(it) }
}
