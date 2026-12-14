package cl.duoc.tutorvirtual.data.model

import java.time.LocalDate

/**
 * Formato del material adjunto. Cada tipo decide cómo se abre (polimorfismo):
 * PDF e imagen se ven DENTRO de la app en modo solo lectura; Word se abre en un
 * visor externo con permiso de solo lectura.
 */
enum class TipoAdjunto(val etiqueta: String, val seVeDentroDeLaApp: Boolean) {
    PDF("PDF", true),
    WORD("Word", false),
    IMAGEN("Imagen", true);

    companion object {
        fun desdeCodigo(codigo: String?): TipoAdjunto = entries.find { it.name == codigo } ?: PDF

        /** Tipos que el docente puede elegir en el selector de archivos. */
        val MIME_PERMITIDOS = arrayOf(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "image/jpeg", "image/png", "image/webp"
        )
    }
}

/** Archivo de material. [ruta] = dónde está guardado DENTRO del celular (carpeta privada de la app). */
data class Adjunto(
    val id: Long,
    val nombreArchivo: String,
    val tipoMime: String,
    val tipo: TipoAdjunto,
    val tamanoBytes: Long,
    val ruta: String = ""
) {
    /** "1,2 MB", "350 KB"... */
    val tamanoLegible: String
        get() = when {
            tamanoBytes >= 1024 * 1024 -> String.format(java.util.Locale.ROOT, "%.1f MB", tamanoBytes / (1024.0 * 1024.0))
            tamanoBytes >= 1024 -> "${tamanoBytes / 1024} KB"
            else -> "$tamanoBytes B"
        }
}

/**
 * Tarea publicada por un docente para una asignatura, con su material adjunto.
 * Se guarda en Room (en el celular). [autorCorreo] identifica a quién la publicó.
 */
data class Tarea(
    val id: Long,
    val titulo: String,
    val descripcion: String,
    val asignatura: Asignatura,
    val fechaEntrega: LocalDate?,
    val autorCorreo: String,
    val autorNombre: String,
    val adjuntos: List<Adjunto> = emptyList()
)

/** Usuario visto por el administrador. */
data class UsuarioResumen(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: Rol
)
