package com.example.gestorequipos.datos

import com.example.gestorequipos.modelo.Adjunto
import com.example.gestorequipos.modelo.Ciclo
import com.example.gestorequipos.modelo.Entrega
import com.example.gestorequipos.modelo.EstiloAvatar
import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.InformeContribucion
import com.example.gestorequipos.modelo.NivelPeso
import com.example.gestorequipos.modelo.PlantillaPesos
import com.example.gestorequipos.modelo.Proyecto
import com.example.gestorequipos.modelo.Tarea
import com.example.gestorequipos.modelo.TipoAdjunto
import com.example.gestorequipos.modelo.TipoPlan
import com.example.gestorequipos.modelo.Usuario
import java.time.LocalDate
import java.time.LocalDateTime

object DatosEjemplo {

    val ernesto = Usuario("u1", "Ernesto Berthon", "ernestoberthon2022@gmail.com", TipoPlan.GRATIS, EstiloAvatar.ADVENTURER)
    val mauricio = Usuario("u2", "Mauricio Miranda", "mauriciomirandam1@upb.edu", TipoPlan.PREMIUM, EstiloAvatar.BOTTTS)
    val ana = Usuario("u3", "Ana Torres", "ana.torres@ejemplo.com", TipoPlan.GRATIS, EstiloAvatar.LORELEI)
    val bruno = Usuario("u4", "Bruno Díaz", "bruno.diaz@ejemplo.com", TipoPlan.PREMIUM, EstiloAvatar.FUN_EMOJI)
    val camila = Usuario("u5", "Camila Rojas", "camila.rojas@ejemplo.com", TipoPlan.GRATIS, EstiloAvatar.ADVENTURER)
    val diego = Usuario("u6", "Diego Pérez", "diego.perez@ejemplo.com", TipoPlan.PREMIUM, EstiloAvatar.INITIALS)

    val usuarios = listOf(ernesto, mauricio, ana, bruno, camila, diego)

    val usuarioActual = ernesto

    val tallaS = NivelPeso("n1", "S", 1)
    val tallaM = NivelPeso("n2", "M", 2)
    val tallaL = NivelPeso("n3", "L", 3)
    val tallaXL = NivelPeso("n4", "XL", 5)

    val plantillaTallas = PlantillaPesos(
        id = "pl1",
        nombre = "Tallas de camiseta",
        niveles = listOf(tallaS, tallaM, tallaL, tallaXL)
    )

    /** Plantilla creada por un usuario. */
    val plantillaFibonacci = PlantillaPesos(
        id = "pl2",
        nombre = "Fibonacci",
        niveles = listOf(1, 2, 3, 5, 8).map { NivelPeso("f$it", "$it", it) },
        creadorId = ernesto.id,
        creadorNombre = ernesto.nombre
    )

    val tareaDisenarPantallas = Tarea(
        id = "t1",
        titulo = "Diseñar las pantallas en Figma",
        descripcion = "Las pantallas de inicio, mapa y perfil, con la paleta del proyecto.",
        fechaLimite = LocalDate.of(2026, 11, 13),
        responsable = camila,
        peso = tallaL,
        cantidadVotos = 4,
        entregas = listOf(
            Entrega(
                id = "e1",
                autor = camila,
                mensaje = "Les dejo el diseño final y el enlace al prototipo.",
                fecha = LocalDateTime.of(2026, 11, 12, 18, 30),
                adjuntos = listOf(
                    Adjunto(TipoAdjunto.ARCHIVO, "diseno_pantallas.pdf", archivoId = "a-ejemplo-1"),
                    Adjunto(TipoAdjunto.ENLACE, "https://figma.com/file/app-reciclaje")
                ),
                revisor = ana,
                aprobada = true
            )
        ),
        estado = EstadoTarea.HECHA,
        fueATiempo = true
    )

    val tareaHistoriasDeUsuario = Tarea(
        id = "t2",
        titulo = "Redactar las historias de usuario",
        descripcion = "Una historia por cada función, con sus criterios de aceptación.",
        fechaLimite = LocalDate.of(2026, 11, 14),
        responsable = ana,
        peso = tallaM,
        cantidadVotos = 4,
        entregas = listOf(
            Entrega(
                id = "e2",
                autor = ana,
                mensaje = "Primera versión de las historias de usuario.",
                fecha = LocalDateTime.of(2026, 11, 14, 10, 0),
                adjuntos = listOf(
                    Adjunto(TipoAdjunto.NOTA, "Son 8 historias, todavía sin criterios de aceptación.")
                ),
                revisor = bruno,
                aprobada = false
            ),
            Entrega(
                id = "e3",
                autor = ana,
                mensaje = "Agregué los criterios de aceptación que faltaban.",
                fecha = LocalDateTime.of(2026, 11, 15, 21, 15),
                adjuntos = listOf(
                    Adjunto(TipoAdjunto.ARCHIVO, "historias_de_usuario_v2.pdf", archivoId = "a-ejemplo-2")
                ),
                revisor = bruno,
                aprobada = true
            )
        ),
        estado = EstadoTarea.HECHA,
        fueATiempo = false
    )

    val tareaConfigurarRepositorio = Tarea(
        id = "t3",
        titulo = "Configurar el repositorio",
        descripcion = "Crear el repositorio en GitHub con la estructura base, el .gitignore y una rama por persona.",
        fechaLimite = LocalDate.of(2026, 11, 18),
        responsable = diego,
        peso = tallaS,
        cantidadVotos = 4,
        entregas = listOf(
            Entrega(
                id = "e4",
                autor = diego,
                mensaje = "Repositorio creado con la estructura base del proyecto.",
                fecha = LocalDateTime.of(2026, 11, 17, 16, 45),
                adjuntos = listOf(
                    Adjunto(TipoAdjunto.ENLACE, "https://github.com/equipo/app-reciclaje"),
                    Adjunto(TipoAdjunto.NOTA, "La rama principal está protegida.")
                ),
                revisor = null,
                aprobada = null
            )
        ),
        estado = EstadoTarea.EN_REVISION,
        fueATiempo = true
    )

    val tareaInicioDeSesion = Tarea(
        id = "t4",
        titulo = "Implementar el inicio de sesión",
        fechaLimite = LocalDate.of(2026, 11, 20),
        responsable = bruno,
        peso = null,
        cantidadVotos = 2,
        entregas = emptyList(),
        estado = EstadoTarea.EN_PROGRESO,
        fueATiempo = false
    )

    val tareaPresentacion = Tarea(
        id = "t5",
        titulo = "Preparar la presentación final",
        fechaLimite = LocalDate.of(2026, 11, 22),
        responsable = null,
        peso = null,
        cantidadVotos = 0,
        entregas = emptyList(),
        estado = EstadoTarea.PENDIENTE,
        fueATiempo = false
    )

    val cicloPrototipo = Ciclo(
        id = "c1",
        meta = "Tener un prototipo navegable de la app",
        inicio = LocalDate.of(2026, 11, 9),
        fin = LocalDate.of(2026, 11, 22),
        coordinador = bruno,
        tareas = listOf(
            tareaDisenarPantallas,
            tareaHistoriasDeUsuario,
            tareaConfigurarRepositorio,
            tareaInicioDeSesion,
            tareaPresentacion
        ),
        cerrado = false,
        metaCumplida = false
    )

    val proyectoReciclaje = Proyecto(
        id = "p1",
        nombre = "App de reciclaje",
        creador = ernesto,
        miembros = listOf(ernesto, mauricio, ana, bruno, camila, diego),
        plantilla = plantillaTallas,
        recompensasActivas = true,
        ciclos = listOf(cicloPrototipo)
    )

    val tareaBuscarFuentes = Tarea(
        id = "t6",
        titulo = "Buscar fuentes bibliográficas",
        fechaLimite = LocalDate.of(2026, 11, 19),
        responsable = diego,
        peso = null,
        cantidadVotos = 0,
        entregas = listOf(
            Entrega(
                id = "e5",
                autor = diego,
                mensaje = "Encontré cinco libros y dos artículos útiles.",
                fecha = LocalDateTime.of(2026, 11, 18, 20, 0),
                adjuntos = listOf(
                    Adjunto(TipoAdjunto.ENLACE, "https://biblioteca.universidad.edu/lista-fuentes")
                ),
                revisor = ana,
                aprobada = true
            )
        ),
        estado = EstadoTarea.HECHA,
        fueATiempo = true
    )

    val tareaEscribirIntroduccion = Tarea(
        id = "t7",
        titulo = "Escribir la introducción",
        fechaLimite = LocalDate.of(2026, 11, 24),
        responsable = ana,
        peso = null,
        cantidadVotos = 0,
        entregas = emptyList(),
        estado = EstadoTarea.EN_PROGRESO,
        fueATiempo = false
    )

    val cicloBorrador = Ciclo(
        id = "c2",
        meta = "Terminar el borrador del ensayo",
        inicio = LocalDate.of(2026, 11, 16),
        fin = LocalDate.of(2026, 11, 27),
        coordinador = ana,
        tareas = listOf(tareaBuscarFuentes, tareaEscribirIntroduccion),
        cerrado = false,
        metaCumplida = false
    )

    val proyectoEnsayo = Proyecto(
        id = "p2",
        nombre = "Ensayo de Historia",
        creador = ernesto,
        miembros = listOf(ernesto, ana, bruno, diego),
        plantilla = null,
        recompensasActivas = false,
        ciclos = listOf(cicloBorrador)
    )

    val proyectos = listOf(proyectoReciclaje, proyectoEnsayo)

    val informeReciclaje = listOf(
        InformeContribucion(ernesto, tareasHechas = 0, porcentajeATiempo = 0.0, puntos = 0, racha = 0),
        InformeContribucion(mauricio, tareasHechas = 0, porcentajeATiempo = 0.0, puntos = 0, racha = 0),
        InformeContribucion(ana, tareasHechas = 1, porcentajeATiempo = 0.0, puntos = 10, racha = 0),
        InformeContribucion(bruno, tareasHechas = 0, porcentajeATiempo = 0.0, puntos = 0, racha = 0),
        InformeContribucion(camila, tareasHechas = 1, porcentajeATiempo = 100.0, puntos = 30, racha = 2),
        InformeContribucion(diego, tareasHechas = 0, porcentajeATiempo = 0.0, puntos = 5, racha = 1)
    )

    val informeEnsayo = listOf(
        InformeContribucion(ernesto, tareasHechas = 0, porcentajeATiempo = 0.0, puntos = null, racha = null),
        InformeContribucion(ana, tareasHechas = 0, porcentajeATiempo = 0.0, puntos = null, racha = null),
        InformeContribucion(bruno, tareasHechas = 0, porcentajeATiempo = 0.0, puntos = null, racha = null),
        InformeContribucion(diego, tareasHechas = 1, porcentajeATiempo = 100.0, puntos = null, racha = null)
    )

    val informesPorProyecto = mapOf(
        proyectoReciclaje to informeReciclaje,
        proyectoEnsayo to informeEnsayo
    )
}
