package cl.duoc.tutorvirtual.validation

import cl.duoc.tutorvirtual.data.model.Asignatura

data class TareaErrores(
    val titulo: String? = null,
    val descripcion: String? = null,
    val asignatura: String? = null
) {
    val hayErrores: Boolean get() = listOf(titulo, descripcion, asignatura).any { it != null }
}

/** Reglas del formulario de tarea que publica un docente. */
object TareaValidator {

    const val TITULO_MIN = 5
    const val TITULO_MAX = 80
    const val DESCRIPCION_MIN = 10
    const val DESCRIPCION_MAX = 1000
    const val MAX_BYTES_ADJUNTO = 10L * 1024 * 1024

    fun validarTitulo(titulo: String): String? {
        val t = titulo.trim()
        return when {
            t.isEmpty() -> "El título es obligatorio"
            t.length < TITULO_MIN -> "Mínimo $TITULO_MIN caracteres"
            t.length > TITULO_MAX -> "Máximo $TITULO_MAX caracteres"
            else -> null
        }
    }

    fun validarDescripcion(descripcion: String): String? {
        val d = descripcion.trim()
        return when {
            d.isEmpty() -> "Describe la tarea o el material"
            d.length < DESCRIPCION_MIN -> "Mínimo $DESCRIPCION_MIN caracteres"
            d.length > DESCRIPCION_MAX -> "Máximo $DESCRIPCION_MAX caracteres"
            else -> null
        }
    }

    fun validarAsignatura(asignatura: Asignatura?): String? =
        if (asignatura == null) "Selecciona la asignatura" else null

    /** Revisión previa a la subida: tamaño y formato (el backend vuelve a validarlo). */
    fun validarArchivo(nombre: String, tamanoBytes: Long): String? {
        val n = nombre.lowercase()
        val extensionValida = listOf(".pdf", ".doc", ".docx", ".jpg", ".jpeg", ".png", ".webp").any { n.endsWith(it) }
        return when {
            tamanoBytes <= 0 -> "El archivo está vacío"
            tamanoBytes > MAX_BYTES_ADJUNTO -> "El archivo supera el máximo de 10 MB"
            !extensionValida -> "Formato no permitido. Usa PDF, Word o imagen"
            else -> null
        }
    }

    fun validarTodo(titulo: String, descripcion: String, asignatura: Asignatura?) = TareaErrores(
        titulo = validarTitulo(titulo),
        descripcion = validarDescripcion(descripcion),
        asignatura = validarAsignatura(asignatura)
    )
}
