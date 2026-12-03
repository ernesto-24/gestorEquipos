package com.example.gestorequipos.datos.repositorio

import com.example.gestorequipos.modelo.EstadoTarea
import com.example.gestorequipos.modelo.InformeContribucion
import com.example.gestorequipos.modelo.Proyecto

/**
 * Calcula el informe de contribución de cada miembro a partir de las tareas del proyecto.
 *  - tareasHechas: tareas HECHAS de las que es responsable
 *  - porcentajeATiempo: de esas, cuántas se entregaron a tiempo
 *  - puntos (si hay recompensas): 10 × peso a tiempo, 5 × peso tarde (peso 1 si no tiene)
 *  - racha (si hay recompensas): tareas a tiempo seguidas, contando desde la más reciente
 */
object CalculadoraInforme {

    fun calcular(proyecto: Proyecto): List<InformeContribucion> {
        val tareas = proyecto.ciclos.flatMap { it.tareas }
        return proyecto.miembros.map { miembro ->
            val hechas = tareas
                .filter { it.responsable?.id == miembro.id && it.estado == EstadoTarea.HECHA }
                .sortedByDescending { it.fechaLimite }
            val aTiempo = hechas.count { it.fueATiempo }
            InformeContribucion(
                usuario = miembro,
                tareasHechas = hechas.size,
                porcentajeATiempo = if (hechas.isEmpty()) 0.0 else aTiempo * 100.0 / hechas.size,
                puntos = if (proyecto.recompensasActivas) {
                    hechas.sumOf { (it.peso?.valor ?: 1) * if (it.fueATiempo) 10 else 5 }
                } else null,
                racha = if (proyecto.recompensasActivas) hechas.takeWhile { it.fueATiempo }.size else null
            )
        }
    }
}
