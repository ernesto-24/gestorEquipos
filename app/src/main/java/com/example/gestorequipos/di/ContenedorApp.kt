package com.example.gestorequipos.di

import android.app.Application
import android.content.Context
import com.example.gestorequipos.datos.local.AppDatabase
import com.example.gestorequipos.datos.local.CargadorDatosIniciales
import com.example.gestorequipos.datos.remoto.ClienteRetrofit
import com.example.gestorequipos.datos.remoto.ClienteSQLiteCloud
import com.example.gestorequipos.datos.remoto.DiceBearApi
import com.example.gestorequipos.datos.repositorio.AvatarRepositorio
import com.example.gestorequipos.datos.repositorio.HistorialAvatarRepositorio
import com.example.gestorequipos.datos.repositorio.ProyectoRepositorio
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.datos.repositorio.TareaRepositorio
import com.example.gestorequipos.datos.sesion.GestorSesion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Crea una sola vez la base de datos y los repositorios, y los comparte con toda la app. */
class ContenedorApp(context: Context) {

    val baseDatos: AppDatabase = AppDatabase.obtener(context)
    val gestorSesion = GestorSesion(context.applicationContext)
    val api: DiceBearApi = ClienteRetrofit.api

    val sesionRepositorio = SesionRepositorio(baseDatos.usuarioDao(), gestorSesion)
    val proyectoRepositorio = ProyectoRepositorio(baseDatos)
    val tareaRepositorio = TareaRepositorio(baseDatos)
    val avatarRepositorio = AvatarRepositorio(
        baseDatos.avatarDao(),
        baseDatos.usuarioDao(),
        api,
        HistorialAvatarRepositorio(ClienteSQLiteCloud.api)
    )

    suspend fun inicializar() = CargadorDatosIniciales.cargarSiVacia(baseDatos)
}

class GestorEquiposApp : Application() {

    lateinit var contenedor: ContenedorApp
        private set

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        contenedor = ContenedorApp(this)
        alcance.launch { contenedor.inicializar() }
    }
}
