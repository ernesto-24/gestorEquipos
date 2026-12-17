package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.gestorequipos.di.ContenedorApp
import com.example.gestorequipos.di.GestorEquiposApp

/**
 * Crea los ViewModels con los repositorios de [ContenedorApp] (sin Hilt).
 * Los que dependen de un id (proyecto, tarea) tienen su propia fábrica que recibe ese id;
 * en la pantalla se piden con `viewModel(key = ...)` para tener uno por id.
 */
object FabricaViewModel {

    val general: ViewModelProvider.Factory = viewModelFactory {
        initializer { AccesoViewModel(contenedor().sesionRepositorio) }
        initializer { MisProyectosViewModel(contenedor().sesionRepositorio, contenedor().proyectoRepositorio) }
        initializer { PremiumViewModel(contenedor().sesionRepositorio) }
        initializer { AvatarViewModel(contenedor().avatarRepositorio, contenedor().sesionRepositorio) }
        initializer { PerfilViewModel(contenedor().avatarRepositorio, contenedor().sesionRepositorio) }
        // Moldes de práctica
        initializer { ConsejoViewModel(contenedor().consejoRepositorio) }
        initializer { NotasViewModel(contenedor().notaRepositorio) }
    }

    fun proyecto(proyectoId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val contenedor = contenedor()
            ProyectoViewModel(
                proyectoId,
                contenedor.proyectoRepositorio,
                contenedor.tareaRepositorio,
                contenedor.sesionRepositorio
            )
        }
    }

    fun tarea(tareaId: String, proyectoId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val contenedor = contenedor()
            TareaViewModel(
                tareaId,
                proyectoId,
                contenedor.tareaRepositorio,
                contenedor.proyectoRepositorio,
                contenedor.sesionRepositorio,
                contenedor.archivosLocales
            )
        }
    }

    fun cierreCiclo(proyectoId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer { CierreCicloViewModel(proyectoId, contenedor().proyectoRepositorio, contenedor().sesionRepositorio) }
    }

    private fun CreationExtras.contenedor(): ContenedorApp =
        (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as GestorEquiposApp).contenedor
}
