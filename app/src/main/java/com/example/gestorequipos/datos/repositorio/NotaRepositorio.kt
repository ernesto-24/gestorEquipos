package com.example.gestorequipos.datos.repositorio

import com.example.gestorequipos.datos.local.dao.NotaDao
import com.example.gestorequipos.datos.local.entidades.NotaEntity
import com.example.gestorequipos.datos.local.entidades.toModel
import com.example.gestorequipos.modelo.Nota
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repositorio: une el DAO con el ViewModel.
 * Recibe y entrega Models; por dentro usa Entities.
 */
class NotaRepositorio(private val notaDao: NotaDao) {

    /** Lista de notas que se actualiza sola. map convierte cada Entity en Model. */
    val notas: Flow<List<Nota>> = notaDao.observarTodas()
        .map { lista -> lista.map { it.toModel() } }

    suspend fun agregar(texto: String) {
        // id = 0 para que Room genere uno nuevo.
        notaDao.insertar(NotaEntity(texto = texto, creadaEn = System.currentTimeMillis()))
    }

    suspend fun borrar(nota: Nota) {
        // Para @Delete basta con el id correcto; volvemos a armar la Entity desde el Model.
        notaDao.borrar(NotaEntity(id = nota.id, texto = nota.texto, creadaEn = nota.creadaEn))
    }
}
