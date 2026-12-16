package cl.duoc.tutorvirtual.validation

/** Reglas para cualquier archivo que se sube: material del hito o archivo de un comentario. */
object ArchivoValidator {

    // 10 MB como maximo
    const val MAX_BYTES = 10L * 1024 * 1024

    // Extensiones que se aceptan: PDF, Word o imagen
    private val EXTENSIONES = listOf(".pdf", ".doc", ".docx", ".jpg", ".jpeg", ".png", ".webp")

    /** Devuelve el error para mostrar, o null si el archivo esta bien. */
    fun validarArchivo(nombre: String, tamanoBytes: Long): String? {
        val n = nombre.lowercase()
        val extensionValida = EXTENSIONES.any { n.endsWith(it) }
        return when {
            tamanoBytes <= 0 -> "El archivo está vacío"
            tamanoBytes > MAX_BYTES -> "El archivo supera el máximo de 10 MB"
            !extensionValida -> "Formato no permitido. Usa PDF, Word o imagen"
            else -> null
        }
    }
}
