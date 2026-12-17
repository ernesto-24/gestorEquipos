package com.example.gestorequipos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.NotaRepositorio
import com.example.gestorequipos.modelo.Nota
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** ViewModel del molde de Room: expone la lista y las acciones agregar/borrar. */
class NotasViewModel(
    private val repositorio: NotaRepositorio
) : ViewModel() {

    // stateIn convierte el Flow de Room en StateFlow (siempre tiene un valor para la pantalla).
    //  - WhileSubscribed(5_000): escucha a Room mientras la pantalla está abierta (+5 s al girar).
    //  - emptyList(): valor inicial antes de que Room responda.
    val notas: StateFlow<List<Nota>> = repositorio.notas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun agregar(texto: String) {
        if (texto.isBlank()) return // no guardamos notas vacías
        viewModelScope.launch { repositorio.agregar(texto.trim()) }
    }

    fun borrar(nota: Nota) {
        viewModelScope.launch { repositorio.borrar(nota) }
    }
    // No hace falta recargar la lista: el Flow de Room avisa solo cuando la tabla cambia.
}
