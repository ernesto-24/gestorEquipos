package com.example.gestorequipos.datos.repositorio

import com.example.gestorequipos.datos.local.dao.CopiaLocal
import com.example.gestorequipos.datos.local.entidades.AdjuntoEntity
import com.example.gestorequipos.datos.local.entidades.CicloEntity
import com.example.gestorequipos.datos.local.entidades.EntregaEntity
import com.example.gestorequipos.datos.local.entidades.MiembroEntity
import com.example.gestorequipos.datos.local.entidades.NivelPesoEntity
import com.example.gestorequipos.datos.local.entidades.PlantillaEntity
import com.example.gestorequipos.datos.local.entidades.ProyectoEntity
import com.example.gestorequipos.datos.local.entidades.TareaEntity
import com.example.gestorequipos.datos.local.entidades.UsuarioEntity
import com.example.gestorequipos.datos.remoto.FotoNube
import com.example.gestorequipos.datos.remoto.NivelRemoto
import com.example.gestorequipos.datos.remoto.VotoRemoto
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.TipoAdjunto
import com.example.gestorequipos.modelo.TipoPlan
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

/**
 * Convierte la foto de la nube en filas de Room.
 *  - Si alguien que aparece en un proyecto ya no está en la nube (borró su cuenta), se crea
 *    un "Usuario eliminado" para no romper las claves foráneas de Room.
 *  - El peso de cada tarea es el nivel más votado de la plantilla del proyecto (en empate, el más alto).
 *  - Las filas con fechas mal escritas se saltan en vez de cerrar la app.
 *  - Lo que quedó huérfano en la nube (por ejemplo, alguien borró un proyecto a mano desde la consola
 *    sin borrar sus miembros o ciclos) se ignora: Room rechazaría esas filas y la app se cerraría.
 */
fun FotoNube.aCopiaLocal(): CopiaLocal {
    val idsPlantillas = plantillas.map { it.id }.toSet()
    val nivelesValidos = niveles.filter { it.plantillaId in idsPlantillas }
    val proyectosLocales = proyectos.map {
        // Si su plantilla ya no existe, el proyecto queda sin estimación de pesos.
        val plantilla = it.plantillaId?.takeIf { id -> id in idsPlantillas }
        ProyectoEntity(it.id, it.nombre, it.creadorId, plantilla, it.recompensasActivas != 0)
    }
    val idsProyectos = proyectosLocales.map { it.id }.toSet()
    val ciclosLocales = ciclos.filter { it.proyectoId in idsProyectos }.mapNotNull { c ->
        CicloEntity(
            id = c.id,
            proyectoId = c.proyectoId,
            meta = c.meta,
            inicio = fecha(c.inicio) ?: return@mapNotNull null,
            fin = fecha(c.fin) ?: return@mapNotNull null,
            coordinadorId = c.coordinadorId,
            cerrado = c.cerrado != 0,
            metaCumplida = c.metaCumplida != 0
        )
    }
    val idsCiclos = ciclosLocales.map { it.id }.toSet()

    // Para cada ciclo, los niveles de la plantilla que usa su proyecto.
    val plantillaDeProyecto = proyectosLocales.associate { it.id to it.plantillaId }
    val nivelesDePlantilla = nivelesValidos.groupBy { it.plantillaId }
    val nivelesDeCiclo = ciclosLocales.associate { c ->
        c.id to nivelesDePlantilla[plantillaDeProyecto[c.proyectoId]].orEmpty()
    }
    val votosDeTarea = votos.groupBy { it.tareaId }

    val tareasLocales = tareas.filter { it.cicloId in idsCiclos }.mapNotNull { t ->
        val (peso, cantidadVotos) = pesoVotado(votosDeTarea[t.id].orEmpty(), nivelesDeCiclo[t.cicloId].orEmpty())
        TareaEntity(
            id = t.id,
            cicloId = t.cicloId,
            titulo = t.titulo,
            descripcion = t.descripcion.orEmpty(),
            fechaLimite = fecha(t.fechaLimite) ?: return@mapNotNull null,
            responsableId = t.responsableId,
            pesoId = peso,
            cantidadVotos = cantidadVotos,
            estado = EstadoTarea.entries.firstOrNull { it.name == t.estado } ?: EstadoTarea.PENDIENTE,
            fueATiempo = t.fueATiempo != 0
        )
    }
    val idsTareas = tareasLocales.map { it.id }.toSet()

    val entregasLocales = entregas.filter { it.tareaId in idsTareas }.mapNotNull { e ->
        EntregaEntity(
            id = e.id,
            tareaId = e.tareaId,
            autorId = e.autorId,
            mensaje = e.mensaje,
            fecha = fechaHora(e.fecha) ?: return@mapNotNull null,
            revisorId = e.revisorId,
            aprobada = e.aprobada?.let { it != 0 }
        )
    }
    val idsEntregas = entregasLocales.map { it.id }.toSet()

    val adjuntosLocales = adjuntos.filter { it.entregaId in idsEntregas }.map { a ->
        AdjuntoEntity(
            id = a.id,
            entregaId = a.entregaId,
            tipo = tipoDeAdjunto(a.tipo),
            contenido = a.contenido,
            archivoId = a.archivoId
        )
    }

    val miembrosLocales = miembros.filter { it.proyectoId in idsProyectos }.map { MiembroEntity(it.proyectoId, it.usuarioId) }

    // Usuarios de la nube, más un "Usuario eliminado" por cada id que se usa y ya no existe.
    val usuariosLocales = usuarios.map { it.aEntidad() }
    val conocidos = usuariosLocales.map { it.id }.toSet()
    val usados = proyectosLocales.map { it.creadorId } +
        miembrosLocales.map { it.usuarioId } +
        ciclosLocales.map { it.coordinadorId } +
        tareasLocales.mapNotNull { it.responsableId } +
        entregasLocales.flatMap { listOfNotNull(it.autorId, it.revisorId) }
    val eliminados = usados.toSet().minus(conocidos).map { id ->
        UsuarioEntity(id, "Usuario eliminado", correo = "", TipoPlan.GRATIS, EstiloAvatar.INITIALS)
    }

    return CopiaLocal(
        usuarios = usuariosLocales + eliminados,
        plantillas = plantillas.map { PlantillaEntity(it.id, it.nombre, it.creadorId, it.creadorNombre) },
        niveles = nivelesValidos.map { NivelPesoEntity(it.id, it.plantillaId, it.etiqueta, it.valor, it.orden) },
        proyectos = proyectosLocales,
        miembros = miembrosLocales,
        ciclos = ciclosLocales,
        tareas = tareasLocales,
        entregas = entregasLocales,
        adjuntos = adjuntosLocales
    )
}

/**
 * El nivel más votado (en empate, el de mayor valor) y cuántos votos válidos hay.
 * Solo cuentan los votos a niveles de [nivelesValidos] (la plantilla actual del proyecto).
 */
fun pesoVotado(votos: List<VotoRemoto>, nivelesValidos: List<NivelRemoto>): Pair<String?, Int> {
    val porId = nivelesValidos.associateBy { it.id }
    val validos = votos.filter { it.nivelId in porId }
    val ganador = validos
        .groupingBy { it.nivelId }
        .eachCount()
        .maxWithOrNull(compareBy<Map.Entry<String, Int>> { it.value }.thenBy { porId.getValue(it.key).valor })
        ?.key
    return ganador to validos.size
}

private fun fecha(texto: String): LocalDate? = try {
    LocalDate.parse(texto)
} catch (_: DateTimeParseException) {
    null
}

private fun fechaHora(texto: String): LocalDateTime? = try {
    LocalDateTime.parse(texto)
} catch (_: DateTimeParseException) {
    null
}

/** Las entregas viejas guardaban "PDF" (solo el nombre, sin archivo): hoy son ARCHIVO. Lo desconocido, NOTA. */
private fun tipoDeAdjunto(texto: String): TipoAdjunto =
    if (texto == "PDF") TipoAdjunto.ARCHIVO
    else TipoAdjunto.entries.firstOrNull { it.name == texto } ?: TipoAdjunto.NOTA
