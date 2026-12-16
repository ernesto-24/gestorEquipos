package com.example.gestorequipos.datos.remoto

import androidx.annotation.Keep

// Filas de la nube tal como llegan en la sincronización (los booleanos llegan como 0/1).

@Keep
data class ProyectoRemoto(
    val id: String,
    val nombre: String,
    val creadorId: String,
    val plantillaId: String?,
    val recompensasActivas: Int
)

@Keep
data class MiembroRemoto(val proyectoId: String, val usuarioId: String)

@Keep
data class PlantillaRemota(
    val id: String,
    val nombre: String,
    val creadorId: String?,
    val creadorNombre: String? = null
)

@Keep
data class NivelRemoto(
    val id: String,
    val plantillaId: String,
    val etiqueta: String,
    val valor: Int,
    val orden: Int
)

@Keep
data class CicloRemoto(
    val id: String,
    val proyectoId: String,
    val meta: String,
    val inicio: String,
    val fin: String,
    val coordinadorId: String,
    val cerrado: Int,
    val metaCumplida: Int
)

@Keep
data class TareaRemota(
    val id: String,
    val cicloId: String,
    val titulo: String,
    val fechaLimite: String,
    val responsableId: String?,
    val estado: String,
    val fueATiempo: Int,
    val descripcion: String? = null
)

@Keep
data class VotoRemoto(val tareaId: String, val usuarioId: String, val nivelId: String)

@Keep
data class EntregaRemota(
    val id: String,
    val tareaId: String,
    val autorId: String,
    val mensaje: String,
    val fecha: String,
    val revisorId: String?,
    val aprobada: Int?
)

@Keep
data class AdjuntoRemoto(
    val id: String,
    val entregaId: String,
    val tipo: String,
    val contenido: String,
    val archivoId: String?
)

/** Todo lo que un usuario necesita ver de la nube: sus proyectos con todo su contenido. */
@Keep
data class FotoNube(
    val proyectos: List<ProyectoRemoto>,
    val miembros: List<MiembroRemoto>,
    val usuarios: List<UsuarioRemoto>,
    val plantillas: List<PlantillaRemota>,
    val niveles: List<NivelRemoto>,
    val ciclos: List<CicloRemoto>,
    val tareas: List<TareaRemota>,
    val votos: List<VotoRemoto>,
    val entregas: List<EntregaRemota>,
    val adjuntos: List<AdjuntoRemoto>
) {
    companion object {
        /**
         * Una sola consulta que devuelve la foto como JSON (una petición en vez de diez).
         * El único valor es el uid del usuario.
         */
        val CONSULTA = """
            WITH mios AS (SELECT proyecto_id FROM miembros WHERE usuario_id = ? AND proyecto_id IN (SELECT id FROM proyectos)),
                 cic AS (SELECT * FROM ciclos WHERE proyecto_id IN (SELECT proyecto_id FROM mios)),
                 tar AS (SELECT * FROM tareas WHERE ciclo_id IN (SELECT id FROM cic)),
                 ent AS (SELECT * FROM entregas WHERE tarea_id IN (SELECT id FROM tar))
            SELECT json_object(
                'proyectos', (SELECT json_group_array(json_object('id', id, 'nombre', nombre, 'creadorId', creador_id,
                    'plantillaId', plantilla_id, 'recompensasActivas', recompensas_activas))
                    FROM proyectos WHERE id IN (SELECT proyecto_id FROM mios)),
                'miembros', (SELECT json_group_array(json_object('proyectoId', proyecto_id, 'usuarioId', usuario_id))
                    FROM miembros WHERE proyecto_id IN (SELECT proyecto_id FROM mios)),
                'usuarios', (SELECT json_group_array(json_object('id', id, 'nombre', nombre, 'correo', correo,
                    'plan', plan, 'estilo_avatar', estilo_avatar))
                    FROM usuarios WHERE id IN (
                        SELECT usuario_id FROM miembros WHERE proyecto_id IN (SELECT proyecto_id FROM mios)
                        UNION SELECT creador_id FROM proyectos WHERE id IN (SELECT proyecto_id FROM mios)
                        UNION SELECT coordinador_id FROM cic
                        UNION SELECT responsable_id FROM tar
                        UNION SELECT autor_id FROM ent
                        UNION SELECT revisor_id FROM ent)),
                'plantillas', (SELECT json_group_array(json_object('id', id, 'nombre', nombre, 'creadorId', creador_id,
                    'creadorNombre', (SELECT nombre FROM usuarios u WHERE u.id = plantillas.creador_id)))
                    FROM plantillas),
                'niveles', (SELECT json_group_array(json_object('id', id, 'plantillaId', plantilla_id, 'etiqueta', etiqueta,
                    'valor', valor, 'orden', orden)) FROM niveles_peso),
                'ciclos', (SELECT json_group_array(json_object('id', id, 'proyectoId', proyecto_id, 'meta', meta,
                    'inicio', inicio, 'fin', fin, 'coordinadorId', coordinador_id, 'cerrado', cerrado,
                    'metaCumplida', meta_cumplida)) FROM cic),
                'tareas', (SELECT json_group_array(json_object('id', id, 'cicloId', ciclo_id, 'titulo', titulo,
                    'descripcion', descripcion, 'fechaLimite', fecha_limite, 'responsableId', responsable_id,
                    'estado', estado, 'fueATiempo', fue_a_tiempo)) FROM tar),
                'votos', (SELECT json_group_array(json_object('tareaId', tarea_id, 'usuarioId', usuario_id, 'nivelId', nivel_id))
                    FROM votos WHERE tarea_id IN (SELECT id FROM tar)),
                'entregas', (SELECT json_group_array(json_object('id', id, 'tareaId', tarea_id, 'autorId', autor_id,
                    'mensaje', mensaje, 'fecha', fecha, 'revisorId', revisor_id, 'aprobada', aprobada)) FROM ent),
                'adjuntos', (SELECT json_group_array(json_object('id', id, 'entregaId', entrega_id, 'tipo', tipo,
                    'contenido', contenido, 'archivoId', archivo_id))
                    FROM adjuntos WHERE entrega_id IN (SELECT id FROM ent))
            ) AS datos
        """.trimIndent()
    }
}

/** La fila que devuelve [FotoNube.CONSULTA]: la foto como texto JSON. */
@Keep
data class FilaFoto(val datos: String)
