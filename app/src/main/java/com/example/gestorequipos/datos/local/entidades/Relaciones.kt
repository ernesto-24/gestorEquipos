package com.example.gestorequipos.datos.local.entidades

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

// Clases de lectura: Room arma el árbol completo (proyecto → ciclos → tareas → entregas)
// a partir de las tablas, para no tener que hacer varias consultas a mano.

data class PlantillaConNiveles(
    @Embedded val plantilla: PlantillaEntity,
    @Relation(parentColumn = "id", entityColumn = "plantillaId")
    val niveles: List<NivelPesoEntity>
)

data class EntregaCompleta(
    @Embedded val entrega: EntregaEntity,
    @Relation(parentColumn = "autorId", entityColumn = "id")
    val autor: UsuarioEntity,
    @Relation(parentColumn = "revisorId", entityColumn = "id")
    val revisor: UsuarioEntity?,
    @Relation(parentColumn = "id", entityColumn = "entregaId")
    val adjuntos: List<AdjuntoEntity>
)

data class TareaCompleta(
    @Embedded val tarea: TareaEntity,
    @Relation(parentColumn = "responsableId", entityColumn = "id")
    val responsable: UsuarioEntity?,
    @Relation(parentColumn = "pesoId", entityColumn = "id")
    val peso: NivelPesoEntity?,
    @Relation(entity = EntregaEntity::class, parentColumn = "id", entityColumn = "tareaId")
    val entregas: List<EntregaCompleta>
)

data class CicloCompleto(
    @Embedded val ciclo: CicloEntity,
    @Relation(parentColumn = "coordinadorId", entityColumn = "id")
    val coordinador: UsuarioEntity,
    @Relation(entity = TareaEntity::class, parentColumn = "id", entityColumn = "cicloId")
    val tareas: List<TareaCompleta>
)

data class ProyectoCompleto(
    @Embedded val proyecto: ProyectoEntity,
    @Relation(parentColumn = "creadorId", entityColumn = "id")
    val creador: UsuarioEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = MiembroEntity::class,
            parentColumn = "proyectoId",
            entityColumn = "usuarioId"
        )
    )
    val miembros: List<UsuarioEntity>,
    @Relation(entity = PlantillaEntity::class, parentColumn = "plantillaId", entityColumn = "id")
    val plantilla: PlantillaConNiveles?,
    @Relation(entity = CicloEntity::class, parentColumn = "id", entityColumn = "proyectoId")
    val ciclos: List<CicloCompleto>
)
