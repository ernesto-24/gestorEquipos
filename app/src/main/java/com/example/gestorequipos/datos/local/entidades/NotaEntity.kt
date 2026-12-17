package com.example.gestorequipos.datos.local.entidades

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.gestorequipos.modelo.Nota

/**
 * Entity: una FILA de la tabla "notas" en SQLite (Room).
 * Esta tabla vive solo en el celular: no se sincroniza con la nube.
 */
@Entity(tableName = "notas")
data class NotaEntity(
    // autoGenerate: Room pone el id (1, 2, 3...). Al insertar se manda 0.
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val texto: String,
    // Fecha en milisegundos (System.currentTimeMillis()). SQLite guarda números sin convertidor.
    val creadaEn: Long
)

/** Mapper: pasa de la fila de Room (Entity) al Model que usa la app. */
fun NotaEntity.toModel() = Nota(id = id, texto = texto, creadaEn = creadaEn)
