package cl.duoc.tutorvirtual.validation

import java.time.LocalDate

data class EventoErrores(
    val titulo: String? = null,
    val descripcion: String? = null,
    val fechaInicio: String? = null,
    val fechaFin: String? = null
) {
    val hayErrores: Boolean get() = listOf(titulo, descripcion, fechaInicio, fechaFin).any { it != null }
}

/** Reglas del formulario de actividad del calendario (docentes). */
object EventoValidator {

    const val TITULO_MIN = 3
    const val TITULO_MAX = 120
    const val DESCRIPCION_MAX = 300

    fun validarTitulo(titulo: String): String? {
        val t = titulo.trim()
        return when {
            t.isEmpty() -> "El nombre de la actividad es obligatorio"
            t.length < TITULO_MIN -> "Mínimo $TITULO_MIN caracteres"
            t.length > TITULO_MAX -> "Máximo $TITULO_MAX caracteres"
            else -> null
        }
    }

    fun validarDescripcion(descripcion: String): String? =
        if (descripcion.trim().length > DESCRIPCION_MAX) "Máximo $DESCRIPCION_MAX caracteres" else null

    fun validarInicio(inicio: LocalDate?): String? = if (inicio == null) "Elige la fecha de inicio" else null

    /** Dependencia entre campos: el término no puede ser anterior al inicio. */
    fun validarFin(inicio: LocalDate?, fin: LocalDate?): String? = when {
        fin == null -> "Elige la fecha de término"
        inicio != null && fin.isBefore(inicio) -> "No puede ser anterior a la fecha de inicio"
        else -> null
    }

    fun validarTodo(titulo: String, descripcion: String, inicio: LocalDate?, fin: LocalDate?) = EventoErrores(
        titulo = validarTitulo(titulo),
        descripcion = validarDescripcion(descripcion),
        fechaInicio = validarInicio(inicio),
        fechaFin = validarFin(inicio, fin)
    )
}
