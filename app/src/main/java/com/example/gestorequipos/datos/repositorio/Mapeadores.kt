package com.example.gestorequipos.datos.repositorio

import com.example.gestorequipos.datos.local.entidades.AdjuntoEntity
import com.example.gestorequipos.datos.local.entidades.CicloCompleto
import com.example.gestorequipos.datos.local.entidades.EntregaCompleta
import com.example.gestorequipos.datos.local.entidades.NivelPesoEntity
import com.example.gestorequipos.datos.local.entidades.PlantillaConNiveles
import com.example.gestorequipos.datos.local.entidades.ProyectoCompleto
import com.example.gestorequipos.datos.local.entidades.TareaCompleta
import com.example.gestorequipos.datos.local.entidades.UsuarioEntity
import com.example.gestorequipos.datos.remoto.UsuarioRemoto
import com.example.gestorequipos.modelo.Adjunto
import com.example.gestorequipos.modelo.Ciclo
import com.example.gestorequipos.modelo.Entrega
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.NivelPeso
import com.example.gestorequipos.modelo.PlantillaPesos
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.Tarea
import com.example.gestorequipos.modelo.TipoPlan
import com.example.gestorequipos.modelo.Usuario

// Conversión de las entidades de Room al modelo de dominio que usan las pantallas.

fun UsuarioEntity.aModelo() = Usuario(id, nombre, correo, plan, estiloAvatar)

fun NivelPesoEntity.aModelo() = NivelPeso(id, etiqueta, valor)

fun PlantillaConNiveles.aModelo() = PlantillaPesos(
    id = plantilla.id,
    nombre = plantilla.nombre,
    niveles = niveles.sortedBy { it.orden }.map { it.aModelo() },
    creadorId = plantilla.creadorId,
    creadorNombre = plantilla.creadorNombre
)

fun AdjuntoEntity.aModelo() = Adjunto(tipo, contenido, archivoId)

fun EntregaCompleta.aModelo() = Entrega(
    id = entrega.id,
    autor = autor.aModelo(),
    mensaje = entrega.mensaje,
    fecha = entrega.fecha,
    adjuntos = adjuntos.map { it.aModelo() },
    revisor = revisor?.aModelo(),
    aprobada = entrega.aprobada
)

fun TareaCompleta.aModelo() = Tarea(
    id = tarea.id,
    titulo = tarea.titulo,
    descripcion = tarea.descripcion,
    fechaLimite = tarea.fechaLimite,
    responsable = responsable?.aModelo(),
    peso = peso?.aModelo(),
    cantidadVotos = tarea.cantidadVotos,
    entregas = entregas.map { it.aModelo() }.sortedBy { it.fecha },
    estado = tarea.estado,
    fueATiempo = tarea.fueATiempo
)

fun CicloCompleto.aModelo() = Ciclo(
    id = ciclo.id,
    meta = ciclo.meta,
    inicio = ciclo.inicio,
    fin = ciclo.fin,
    coordinador = coordinador.aModelo(),
    tareas = tareas.map { it.aModelo() }.sortedBy { it.fechaLimite },
    cerrado = ciclo.cerrado,
    metaCumplida = ciclo.metaCumplida
)

fun ProyectoCompleto.aModelo() = Proyecto(
    id = proyecto.id,
    nombre = proyecto.nombre,
    creador = creador.aModelo(),
    miembros = miembros.map { it.aModelo() }.sortedBy { it.nombre },
    plantilla = plantilla?.aModelo(),
    recompensasActivas = proyecto.recompensasActivas,
    ciclos = ciclos.map { it.aModelo() }.sortedBy { it.inicio }
)

/** Un usuario de la nube como fila de Room. Si trae un plan o estilo que esta versión no conoce, usa el de siempre. */
fun UsuarioRemoto.aEntidad() = UsuarioEntity(
    id = id,
    nombre = nombre,
    correo = correo,
    plan = TipoPlan.entries.firstOrNull { it.name == plan } ?: TipoPlan.GRATIS,
    estiloAvatar = EstiloAvatar.entries.firstOrNull { it.name == estiloAvatar } ?: EstiloAvatar.ADVENTURER
)
