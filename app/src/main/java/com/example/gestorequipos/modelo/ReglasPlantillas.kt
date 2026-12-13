package com.example.gestorequipos.modelo

/** Reglas de las plantillas de pesos (lógica pura, sin Android). */
object ReglasPlantillas {
    const val MAXIMO_NOMBRE = 40
    const val MAXIMO_ETIQUETA = 10
    const val MINIMO_NIVELES = 2
    const val MAXIMO_NIVELES = 8
    const val VALOR_MINIMO = 1
    const val VALOR_MAXIMO = 100

    /** El entero escrito en [texto] si está entre [VALOR_MINIMO] y [VALOR_MAXIMO]; si no, null. */
    fun leerValor(texto: String): Int? = texto.trim().toIntOrNull()?.takeIf { it in VALOR_MINIMO..VALOR_MAXIMO }

    /** null si la plantilla está bien; si no, el primer error. */
    fun validar(nombre: String, niveles: List<NivelNuevo>): String? {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty()) return "Escribe el nombre de la plantilla"
        if (nombreLimpio.length > MAXIMO_NOMBRE) return "El nombre puede tener hasta $MAXIMO_NOMBRE caracteres"
        if (niveles.size !in MINIMO_NIVELES..MAXIMO_NIVELES) {
            return "Una plantilla necesita entre $MINIMO_NIVELES y $MAXIMO_NIVELES niveles"
        }
        val etiquetas = niveles.map { it.etiqueta.trim() }
        if (etiquetas.any { it.isEmpty() || it.length > MAXIMO_ETIQUETA }) {
            return "Cada nivel necesita una etiqueta de hasta $MAXIMO_ETIQUETA caracteres"
        }
        val vistas = mutableSetOf<String>()
        etiquetas.firstOrNull { !vistas.add(it.lowercase()) }?.let { return "Hay dos niveles con la etiqueta «$it»" }
        niveles.firstOrNull { it.valor !in VALOR_MINIMO..VALOR_MAXIMO }?.let {
            return "El valor de «${it.etiqueta.trim()}» debe ser un número entero del $VALOR_MINIMO al $VALOR_MAXIMO"
        }
        if (niveles.map { it.valor }.toSet().size != niveles.size) return "Dos niveles no pueden valer lo mismo"
        return null
    }

    /** Etiquetas sin espacios sobrantes y niveles de menor a mayor valor. */
    fun ordenar(niveles: List<NivelNuevo>): List<NivelNuevo> =
        niveles.map { it.copy(etiqueta = it.etiqueta.trim()) }.sortedBy { it.valor }

    /** Por ejemplo "S=1 · M=2 · L=3 · XL=5". */
    fun resumen(plantilla: PlantillaPesos): String =
        plantilla.niveles.joinToString(" · ") { "${it.etiqueta}=${it.valor}" }
}
