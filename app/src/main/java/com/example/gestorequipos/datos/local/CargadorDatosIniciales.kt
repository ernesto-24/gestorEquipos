package com.example.gestorequipos.datos.local

import androidx.room.withTransaction
import com.example.gestorequipos.datos.DatosEjemplo
import com.example.gestorequipos.datos.local.entidades.AdjuntoEntity
import com.example.gestorequipos.datos.local.entidades.CicloEntity
import com.example.gestorequipos.datos.local.entidades.EntregaEntity
import com.example.gestorequipos.datos.local.entidades.MiembroEntity
import com.example.gestorequipos.datos.local.entidades.NivelPesoEntity
import com.example.gestorequipos.datos.local.entidades.PlantillaEntity
import com.example.gestorequipos.datos.local.entidades.ProyectoEntity
import com.example.gestorequipos.datos.local.entidades.TareaEntity
import com.example.gestorequipos.datos.local.entidades.UsuarioEntity

/**
 * Copia [DatosEjemplo] a Room la primera vez que se abre la app (cuando no hay usuarios).
 * Desde entonces, todos los cambios se guardan en Room.
 */
object CargadorDatosIniciales {

    /** Contraseñas de los usuarios de prueba; el resto usa [CONTRASENA_POR_DEFECTO]. */
    private val contrasenasDePrueba = mapOf(
        "ernestoberthon2022@gmail.com" to "Ernesto2026!",
        "mauriciomirandam1@upb.edu" to "Mauricio2026!"
    )
    private const val CONTRASENA_POR_DEFECTO = "Prueba2026!"

    suspend fun cargarSiVacia(db: AppDatabase) {
        if (db.usuarioDao().contar() > 0) return

        db.withTransaction {
            db.usuarioDao().insertarTodos(
                DatosEjemplo.usuarios.map { u ->
                    val sal = Contrasenas.nuevaSal()
                    val contrasena = contrasenasDePrueba[u.correo] ?: CONTRASENA_POR_DEFECTO
                    UsuarioEntity(u.id, u.nombre, u.correo, Contrasenas.hash(contrasena, sal), sal, u.plan, u.estiloAvatar)
                }
            )

            val plantillas = DatosEjemplo.proyectos.mapNotNull { it.plantilla }.distinctBy { it.id }
            db.plantillaDao().insertarPlantillas(plantillas.map { PlantillaEntity(it.id, it.nombre) })
            db.plantillaDao().insertarNiveles(
                plantillas.flatMap { p ->
                    p.niveles.mapIndexed { i, n -> NivelPesoEntity(n.id, p.id, n.etiqueta, n.valor, orden = i + 1) }
                }
            )

            for (proyecto in DatosEjemplo.proyectos) {
                db.proyectoDao().insertar(
                    ProyectoEntity(proyecto.id, proyecto.nombre, proyecto.creador.id, proyecto.plantilla?.id, proyecto.recompensasActivas)
                )
                db.proyectoDao().insertarMiembros(proyecto.miembros.map { MiembroEntity(proyecto.id, it.id) })

                for (ciclo in proyecto.ciclos) {
                    db.cicloDao().insertar(
                        CicloEntity(
                            ciclo.id, proyecto.id, ciclo.meta, ciclo.inicio, ciclo.fin,
                            ciclo.coordinador.id, ciclo.cerrado, ciclo.metaCumplida
                        )
                    )
                    for (tarea in ciclo.tareas) {
                        db.tareaDao().insertar(
                            TareaEntity(
                                tarea.id, ciclo.id, tarea.titulo, tarea.fechaLimite, tarea.responsable?.id,
                                tarea.peso?.id, tarea.cantidadVotos, tarea.estado, tarea.fueATiempo
                            )
                        )
                        for (entrega in tarea.entregas) {
                            db.entregaDao().insertarConAdjuntos(
                                EntregaEntity(
                                    entrega.id, tarea.id, entrega.autor.id, entrega.mensaje,
                                    entrega.fecha, entrega.revisor?.id, entrega.aprobada
                                ),
                                entrega.adjuntos.map { AdjuntoEntity(entregaId = entrega.id, tipo = it.tipo, contenido = it.contenido) }
                            )
                        }
                    }
                }
            }
        }
    }
}
