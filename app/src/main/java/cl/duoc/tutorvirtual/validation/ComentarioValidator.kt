package cl.duoc.tutorvirtual.validation

/** Reglas del comentario de un hito (separadas de la UI para poder probarlas). */
object ComentarioValidator {

    const val TEXTO_MAX = 1000

    /** Debe haber texto o un archivo; el texto no puede pasar de [TEXTO_MAX] caracteres. */
    fun validar(texto: String, tieneArchivo: Boolean): String? = when {
        texto.isBlank() && !tieneArchivo -> "Escribe un comentario o adjunta un archivo"
        texto.trim().length > TEXTO_MAX -> "Máximo $TEXTO_MAX caracteres"
        else -> null
    }

    /** Mismas reglas de archivo que el material de las tareas: PDF, Word o imagen, hasta 10 MB. */
    fun validarArchivo(nombre: String, tamanoBytes: Long): String? =
        TareaValidator.validarArchivo(nombre, tamanoBytes)
}
