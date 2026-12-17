package com.example.gestorequipos.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gestorequipos.ui.pantallas.AccesoScreen
import com.example.gestorequipos.ui.pantallas.CierreCicloScreen
import com.example.gestorequipos.ui.pantallas.ConsejoScreen
import com.example.gestorequipos.ui.pantallas.ElegirAvatarScreen
import com.example.gestorequipos.ui.pantallas.MisProyectosScreen
import com.example.gestorequipos.ui.pantallas.NotasScreen
import com.example.gestorequipos.ui.pantallas.PerfilScreen
import com.example.gestorequipos.ui.pantallas.PremiumScreen
import com.example.gestorequipos.ui.pantallas.ProyectoScreen
import com.example.gestorequipos.ui.pantallas.TareaScreen
import com.example.gestorequipos.ui.viewmodel.AccesoViewModel
import com.example.gestorequipos.ui.viewmodel.AvatarViewModel
import com.example.gestorequipos.ui.viewmodel.CierreCicloViewModel
import com.example.gestorequipos.ui.viewmodel.ConsejoViewModel
import com.example.gestorequipos.ui.viewmodel.FabricaViewModel
import com.example.gestorequipos.ui.viewmodel.MisProyectosViewModel
import com.example.gestorequipos.ui.viewmodel.NotasViewModel
import com.example.gestorequipos.ui.viewmodel.PerfilViewModel
import com.example.gestorequipos.ui.viewmodel.PremiumViewModel
import com.example.gestorequipos.ui.viewmodel.ProyectoViewModel
import com.example.gestorequipos.ui.viewmodel.TareaViewModel

enum class Pantalla {
    ACCESO,
    MIS_PROYECTOS,
    PROYECTO,
    TAREA,
    CIERRE_CICLO,
    PREMIUM,
    PERFIL,
    ELEGIR_AVATAR,
    PRACTICA_API,
    PRACTICA_ROOM
}

@Composable
fun AppNavegacion() {
    // Un solo AvatarViewModel para toda la app: cada avatar se pide una vez y se reutiliza en todas las pantallas.
    val avatarViewModel: AvatarViewModel = viewModel(factory = FabricaViewModel.general)
    val avatarDe = remember(avatarViewModel) { avatarViewModel::avatarDe }
    CompositionLocalProvider(LocalAvatarDe provides avatarDe) {
        NavegacionPantallas(avatarViewModel)
    }
}

@Composable
private fun NavegacionPantallas(avatarViewModel: AvatarViewModel) {
    val accesoViewModel: AccesoViewModel = viewModel(factory = FabricaViewModel.general)
    val acceso by accesoViewModel.estado.collectAsStateWithLifecycle()

    var pantallaActual by rememberSaveable { mutableStateOf(Pantalla.MIS_PROYECTOS) }
    var proyectoId by rememberSaveable { mutableStateOf<String?>(null) }
    var tareaId by rememberSaveable { mutableStateOf<String?>(null) }

    // Mientras Firebase no responde no sabemos si hay sesión guardada.
    if (!acceso.sesionComprobada) {
        Cargando()
        return
    }

    // Sin sesión siempre se ve el login; con sesión se entra directo a Mis proyectos.
    val pantalla = when {
        acceso.usuario == null -> Pantalla.ACCESO
        pantallaActual == Pantalla.ACCESO -> Pantalla.MIS_PROYECTOS
        pantallaActual in setOf(Pantalla.PROYECTO, Pantalla.CIERRE_CICLO) && proyectoId == null -> Pantalla.MIS_PROYECTOS
        pantallaActual == Pantalla.TAREA && (proyectoId == null || tareaId == null) -> Pantalla.MIS_PROYECTOS
        else -> pantallaActual
    }

    val volver: () -> Unit = {
        pantallaActual = when (pantalla) {
            Pantalla.TAREA, Pantalla.CIERRE_CICLO -> Pantalla.PROYECTO
            Pantalla.ELEGIR_AVATAR, Pantalla.PRACTICA_API, Pantalla.PRACTICA_ROOM -> Pantalla.PERFIL
            else -> Pantalla.MIS_PROYECTOS
        }
    }
    BackHandler(enabled = pantalla != Pantalla.ACCESO && pantalla != Pantalla.MIS_PROYECTOS, onBack = volver)

    when (pantalla) {
        Pantalla.ACCESO -> AccesoScreen(
            estado = acceso,
            onIniciarSesion = accesoViewModel::iniciarSesion,
            onRegistrarse = accesoViewModel::registrarse,
            onRecuperarContrasena = accesoViewModel::recuperarContrasena,
            onCambiarModo = accesoViewModel::cambiarModo
        )

        Pantalla.MIS_PROYECTOS -> {
            val vm: MisProyectosViewModel = viewModel(factory = FabricaViewModel.general)
            val estado by vm.estado.collectAsStateWithLifecycle()
            MisProyectosScreen(
                estado = estado,
                onAbrirProyecto = { id ->
                    proyectoId = id
                    pantallaActual = Pantalla.PROYECTO
                },
                onCrearProyecto = vm::crearProyecto,
                onHaztePremium = { pantallaActual = Pantalla.PREMIUM },
                onAbrirPerfil = { pantallaActual = Pantalla.PERFIL },
                onCerrarSesion = {
                    vm.cerrarSesion()
                    pantallaActual = Pantalla.MIS_PROYECTOS
                },
                onLimpiarError = vm::limpiarError
            )
        }

        Pantalla.PROYECTO -> {
            val id = proyectoId!!
            val vm: ProyectoViewModel = viewModel(key = "proyecto-$id", factory = FabricaViewModel.proyecto(id))
            val estado by vm.estado.collectAsStateWithLifecycle()
            val busqueda by vm.busqueda.collectAsStateWithLifecycle()
            ProyectoScreen(
                estado = estado,
                busqueda = busqueda,
                onVolver = volver,
                onAbrirTarea = { idTarea ->
                    tareaId = idTarea
                    pantallaActual = Pantalla.TAREA
                },
                onCerrarCiclo = { pantallaActual = Pantalla.CIERRE_CICLO },
                onAgregarMiembro = vm::agregarMiembro,
                onBuscarUsuarios = vm::buscarUsuarios,
                onLimpiarBusqueda = vm::limpiarBusqueda,
                onQuitarMiembro = vm::quitarMiembro,
                onCrearTarea = vm::crearTarea,
                onAbrirCiclo = vm::abrirCiclo,
                onCambiarEstimacion = vm::cambiarEstimacion,
                onCambiarRecompensas = vm::cambiarRecompensas,
                onLimpiarError = vm::limpiarError,
                onCambiarCoordinador = vm::cambiarCoordinador,
                onBorrarProyecto = vm::borrarProyecto,
                onSalirDelProyecto = vm::salirDelProyecto,
                onCrearPlantilla = vm::crearPlantilla,
                onBorrarPlantilla = vm::borrarPlantilla,
                onElegirPlantilla = vm::elegirPlantilla
            )
        }

        Pantalla.TAREA -> {
            val idTarea = tareaId!!
            val idProyecto = proyectoId!!
            val vm: TareaViewModel = viewModel(
                key = "tarea-$idTarea",
                factory = FabricaViewModel.tarea(idTarea, idProyecto)
            )
            val estado by vm.estado.collectAsStateWithLifecycle()
            TareaScreen(
                estado = estado,
                onVolver = volver,
                onAsignar = vm::asignar,
                onVotar = vm::votar,
                onEntregar = vm::entregar,
                onRevisar = vm::revisar,
                onLimpiarError = vm::limpiarError,
                onAbrirArchivo = vm::abrirArchivo,
                onArchivoAbierto = vm::archivoAbierto,
                onAgregarArchivo = vm::agregarArchivo,
                onAgregarEnlace = vm::agregarEnlace,
                onAgregarNota = vm::agregarNota,
                onQuitarAdjunto = vm::quitarAdjunto,
                onDescartarBorrador = vm::descartarBorrador,
                onMostrarError = vm::mostrarError
            )
        }

        Pantalla.CIERRE_CICLO -> {
            val id = proyectoId!!
            val vm: CierreCicloViewModel = viewModel(key = "cierre-$id", factory = FabricaViewModel.cierreCiclo(id))
            val estado by vm.estado.collectAsStateWithLifecycle()
            CierreCicloScreen(
                estado = estado,
                onCerrarCiclo = vm::cerrarCiclo,
                onVolverAlProyecto = volver,
                onLimpiarError = vm::limpiarError
            )
        }

        Pantalla.PREMIUM -> {
            val vm: PremiumViewModel = viewModel(factory = FabricaViewModel.general)
            val estado by vm.estado.collectAsStateWithLifecycle()
            PremiumScreen(
                estado = estado,
                onMejorarAPremium = { vm.mejorarAPremium(alTerminar = volver) },
                onVolver = volver,
                onLimpiarError = vm::limpiarError
            )
        }

        Pantalla.PERFIL -> {
            val vm: PerfilViewModel = viewModel(factory = FabricaViewModel.general)
            val estado by vm.estado.collectAsStateWithLifecycle()
            val eliminarCuenta by vm.eliminarCuenta.collectAsStateWithLifecycle()
            PerfilScreen(
                estado = estado,
                onCambiarAvatar = { pantallaActual = Pantalla.ELEGIR_AVATAR },
                onPracticaApi = { pantallaActual = Pantalla.PRACTICA_API },
                onPracticaRoom = { pantallaActual = Pantalla.PRACTICA_ROOM },
                onReintentar = vm::recargar,
                onVolver = volver,
                eliminarCuenta = eliminarCuenta,
                // Sin cuenta ya no hay sesión: se vuelve al login y, al entrar otra vez, a Mis proyectos.
                onEliminarCuenta = { contrasena ->
                    vm.eliminarCuenta(contrasena, alTerminar = { pantallaActual = Pantalla.MIS_PROYECTOS })
                },
                onLimpiarErrorEliminarCuenta = vm::limpiarErrorEliminarCuenta
            )
        }

        Pantalla.ELEGIR_AVATAR -> {
            // En esta pantalla siempre hay sesión: sin usuario, `pantalla` ya sería ACCESO.
            val usuario = acceso.usuario!!
            val estadoAvatar by avatarViewModel.estado.collectAsStateWithLifecycle()
            ElegirAvatarScreen(
                usuario = usuario,
                estado = estadoAvatar,
                onPrevisualizar = avatarViewModel::previsualizar,
                onGuardar = { estilo -> avatarViewModel.guardarEstilo(estilo, alTerminar = volver) },
                onVolver = volver
            )
        }

        // Molde de Retrofit: Consejo del día.
        Pantalla.PRACTICA_API -> {
            val vm: ConsejoViewModel = viewModel(factory = FabricaViewModel.general)
            val estado by vm.estado.collectAsStateWithLifecycle()
            ConsejoScreen(
                estado = estado,
                onOtroConsejo = vm::cargar,
                onVolver = volver
            )
        }

        // Molde de Room: Notas.
        Pantalla.PRACTICA_ROOM -> {
            val vm: NotasViewModel = viewModel(factory = FabricaViewModel.general)
            val notas by vm.notas.collectAsStateWithLifecycle()
            NotasScreen(
                notas = notas,
                onAgregar = vm::agregar,
                onBorrar = vm::borrar,
                onVolver = volver
            )
        }
    }
}
