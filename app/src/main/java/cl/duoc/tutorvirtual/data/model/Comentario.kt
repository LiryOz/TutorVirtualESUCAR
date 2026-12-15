package cl.duoc.tutorvirtual.data.model

import java.time.LocalDateTime

/**
 * Comentario dentro de la conversación de un hito.
 *  - El estudiante cuenta sus avances o dudas (y puede adjuntar su archivo).
 *  - El docente responde.
 * [esDocente] sirve para pintar la burbuja con otro color y para saber quién espera respuesta.
 * [adjunto] reutiliza el mismo modelo de archivo de las tareas (PDF, Word o imagen).
 */
data class Comentario(
    val id: Long = 0,
    val hitoId: Long,
    val autorNombre: String,
    val autorCorreo: String,
    val autorRol: String,
    val esDocente: Boolean,
    val texto: String,
    val fecha: LocalDateTime,
    val adjunto: Adjunto? = null
) {
    fun esMio(miCorreo: String) = autorCorreo.equals(miCorreo, ignoreCase = true)
}

/** Resumen de la conversación de un hito (para la lista de hitos y el inicio). */
data class ResumenConversacion(val cantidad: Int, val ultimoEsDocente: Boolean)
