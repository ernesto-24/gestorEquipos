package com.example.gestorequipos.di

import android.app.Application
import android.content.Context
import com.example.gestorequipos.datos.local.AppDatabase
import com.example.gestorequipos.datos.local.ArchivosLocales
import com.example.gestorequipos.datos.remoto.ClienteRetrofit
import com.example.gestorequipos.datos.remoto.ClienteRetrofitConsejo
import com.example.gestorequipos.datos.remoto.ClienteSQLiteCloud
import com.example.gestorequipos.datos.remoto.DiceBearApi
import com.example.gestorequipos.datos.remoto.UsuariosNube
import com.example.gestorequipos.datos.repositorio.AvatarRepositorio
import com.example.gestorequipos.datos.repositorio.ConsejoRepositorio
import com.example.gestorequipos.datos.repositorio.HistorialAvatarRepositorio
import com.example.gestorequipos.datos.repositorio.NotaRepositorio
import com.example.gestorequipos.datos.repositorio.ProyectoRepositorio
import com.example.gestorequipos.datos.repositorio.SesionRepositorio
import com.example.gestorequipos.datos.repositorio.SincronizadorNube
import com.example.gestorequipos.datos.repositorio.TareaRepositorio
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Crea una sola vez la base de datos y los repositorios, y los comparte con toda la app. */
class ContenedorApp(context: Context) {

    val baseDatos: AppDatabase = AppDatabase.obtener(context)
    val api: DiceBearApi = ClienteRetrofit.api

    val usuariosNube = UsuariosNube(ClienteSQLiteCloud.nube)

    val sesionRepositorio = SesionRepositorio(baseDatos.usuarioDao(), FirebaseAuth.getInstance(), usuariosNube)
    // Vive mientras la app esté abierta: aquí corre la sincronización con la nube.
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val sincronizador = SincronizadorNube(
        ClienteSQLiteCloud.nube,
        baseDatos.sincronizacionDao(),
        idUsuario = { sesionRepositorio.idUsuarioActual },
        alcance = alcance
    )

    val proyectoRepositorio = ProyectoRepositorio(baseDatos, ClienteSQLiteCloud.nube, sincronizador, usuariosNube)
    val tareaRepositorio = TareaRepositorio(baseDatos, ClienteSQLiteCloud.nube, sincronizador)
    val archivosLocales = ArchivosLocales(context.applicationContext)
    val avatarRepositorio = AvatarRepositorio(
        baseDatos.avatarDao(),
        baseDatos.usuarioDao(),
        api,
        HistorialAvatarRepositorio(ClienteSQLiteCloud.api),
        guardarEstiloEnNube = usuariosNube::cambiarEstiloAvatar
    )

    // Moldes de práctica: no tocan la nube ni el sincronizador.
    val consejoRepositorio = ConsejoRepositorio(ClienteRetrofitConsejo.api)
    val notaRepositorio = NotaRepositorio(baseDatos.notaDao())
}

class GestorEquiposApp : Application() {

    lateinit var contenedor: ContenedorApp
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = ContenedorApp(this)
    }
}
