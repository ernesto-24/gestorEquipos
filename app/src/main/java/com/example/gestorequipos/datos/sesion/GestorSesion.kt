package com.example.gestorequipos.datos.sesion

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.almacenSesion: DataStore<Preferences> by preferencesDataStore(name = "sesion")

/** Recuerda qué usuario inició sesión, para no pedir la contraseña cada vez que se abre la app. */
class GestorSesion(private val context: Context) {

    private val claveUsuarioId = stringPreferencesKey("usuario_id")

    val usuarioId: Flow<String?> = context.almacenSesion.data.map { it[claveUsuarioId] }

    suspend fun guardar(usuarioId: String) {
        context.almacenSesion.edit { it[claveUsuarioId] = usuarioId }
    }

    suspend fun borrar() {
        context.almacenSesion.edit { it.remove(claveUsuarioId) }
    }
}
