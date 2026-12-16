package cl.duoc.tutorvirtual.validation

/** Errores del formulario de aviso (null = campo correcto). */
data class AvisoErrores(
    val titulo: String? = null,
    val mensaje: String? = null
) {
    val hayErrores: Boolean get() = titulo != null || mensaje != null
}

/** Reglas del aviso masivo (las mismas que revisa el backend). */
object AvisoValidator {

    const val TITULO_MIN = 5
    const val TITULO_MAX = 80
    const val MENSAJE_MIN = 10
    const val MENSAJE_MAX = 500

    // Titulo obligatorio, entre 5 y 80 letras
    fun validarTitulo(titulo: String): String? {
        val t = titulo.trim()
        return when {
            t.isEmpty() -> "El título es obligatorio"
            t.length < TITULO_MIN -> "Mínimo $TITULO_MIN caracteres"
            t.length > TITULO_MAX -> "Máximo $TITULO_MAX caracteres"
            else -> null
        }
    }

    // Mensaje obligatorio, entre 10 y 500 letras
    fun validarMensaje(mensaje: String): String? {
        val m = mensaje.trim()
        return when {
            m.isEmpty() -> "Escribe el mensaje para los estudiantes"
            m.length < MENSAJE_MIN -> "Mínimo $MENSAJE_MIN caracteres"
            m.length > MENSAJE_MAX -> "Máximo $MENSAJE_MAX caracteres"
            else -> null
        }
    }

    // Revisa los dos campos de una vez (al tocar "Publicar")
    fun validarTodo(titulo: String, mensaje: String) =
        AvisoErrores(titulo = validarTitulo(titulo), mensaje = validarMensaje(mensaje))
}
