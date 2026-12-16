package cl.duoc.tutorvirtual.data.model

/**
 * Formato de un archivo adjunto. Cada tipo decide como se abre (polimorfismo):
 * PDF e imagen se ven DENTRO de la app en modo solo lectura; Word se abre en un
 * visor externo con permiso de solo lectura.
 */
enum class TipoAdjunto(val etiqueta: String, val seVeDentroDeLaApp: Boolean) {
    PDF("PDF", true),
    WORD("Word", false),
    IMAGEN("Imagen", true);

    companion object {
        // Convierte el texto guardado en Room ("PDF") en el valor del enum
        fun desdeCodigo(codigo: String?): TipoAdjunto = entries.find { it.name == codigo } ?: PDF

        /** Tipos que se pueden elegir en el selector de archivos. */
        val MIME_PERMITIDOS = arrayOf(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "image/jpeg", "image/png", "image/webp"
        )
    }
}

/**
 * Archivo guardado en el celular: material del profesor en un hito o archivo de un comentario.
 * [ruta] = donde esta el archivo DENTRO del celular (carpeta privada de la app).
 */
data class Adjunto(
    val id: Long,
    val nombreArchivo: String,
    val tipoMime: String,
    val tipo: TipoAdjunto,
    val tamanoBytes: Long,
    val ruta: String = "",
    val autorNombre: String = ""      // quien lo subio (solo se usa en el material del hito)
) {
    /** "1,2 MB", "350 KB"... */
    val tamanoLegible: String
        get() = when {
            tamanoBytes >= 1024 * 1024 -> String.format(java.util.Locale.ROOT, "%.1f MB", tamanoBytes / (1024.0 * 1024.0))
            tamanoBytes >= 1024 -> "${tamanoBytes / 1024} KB"
            else -> "$tamanoBytes B"
        }
}
