package com.example.gestorequipos.di

import android.app.Application
import android.content.Context
import com.example.gestorequipos.datos.local.AppDatabase
import com.example.gestorequipos.datos.remoto.ClienteRetrofit
import com.example.gestorequipos.datos.remoto.ClienteSQLiteCloud
import com.example.gestorequipos.datos.remoto.DiceBearApi
import com.example.gestorequipos.datos.remoto.UsuariosNube
import com.example.gestorequipos.datos.repositorio.AvatarRepositorio
import com.example.gestorequipos.datos.repositorio.HistorialAvatarRepositorio
import com.example.gestorequipos.datos.repositorio.ProyectoRepositorio
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.datos.repositorio.TareaRepositorio
import com.google.firebase.auth.FirebaseAuth

/** Crea una sola vez la base de datos y los repositorios, y los comparte con toda la app. */
class ContenedorApp(context: Context) {

    val baseDatos: AppDatabase = AppDatabase.obtener(context)
    val api: DiceBearApi = ClienteRetrofit.api

    val usuariosNube = UsuariosNube(ClienteSQLiteCloud.nube)

    val sesionRepositorio = SesionRepositorio(baseDatos.usuarioDao(), FirebaseAuth.getInstance(), usuariosNube)
    val proyectoRepositorio = ProyectoRepositorio(baseDatos)
    val tareaRepositorio = TareaRepositorio(baseDatos)
    val avatarRepositorio = AvatarRepositorio(
        baseDatos.avatarDao(),
        baseDatos.usuarioDao(),
        api,
        HistorialAvatarRepositorio(ClienteSQLiteCloud.api),
        guardarEstiloEnNube = usuariosNube::cambiarEstiloAvatar
    )
}

class GestorEquiposApp : Application() {

    lateinit var contenedor: ContenedorApp
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = ContenedorApp(this)
    }
}
