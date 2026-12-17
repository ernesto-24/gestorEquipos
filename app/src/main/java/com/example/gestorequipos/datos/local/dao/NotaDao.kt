package com.example.gestorequipos.datos.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.gestorequipos.datos.local.entidades.NotaEntity
import kotlinx.coroutines.flow.Flow

/** DAO: las consultas a la tabla "notas". Room escribe el código por nosotros. */
@Dao
interface NotaDao {

    // Flow: cada vez que la tabla cambia, emite la lista nueva sola (no es suspend).
    @Query("SELECT * FROM notas ORDER BY creadaEn DESC")
    fun observarTodas(): Flow<List<NotaEntity>>

    // suspend: escribir en la BD no puede hacerse en el hilo de la pantalla.
    @Insert
    suspend fun insertar(nota: NotaEntity)

    // @Delete busca la fila por su clave primaria (id) y la borra.
    @Delete
    suspend fun borrar(nota: NotaEntity)
}
