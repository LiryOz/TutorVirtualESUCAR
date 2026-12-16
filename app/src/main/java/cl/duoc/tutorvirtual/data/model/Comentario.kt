package cl.duoc.tutorvirtual.data.model

import java.time.LocalDateTime

/**
 * Comentario dentro de la conversacion de un hito.
 *  - El estudiante cuenta sus avances o dudas (y puede adjuntar su archivo).
 *  - El docente responde.
 * [esDocente] sirve para pintar la burbuja con otro color y para saber quien espera respuesta.
 * [adjunto] reutiliza el mismo modelo de archivo del material del hito (PDF, Word o imagen).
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
    // true si el comentario lo escribio el usuario conectado
    fun esMio(miCorreo: String) = autorCorreo.equals(miCorreo, ignoreCase = true)
}

/** Resumen de la conversacion de un hito (para la lista de hitos y el inicio). */
data class ResumenConversacion(val cantidad: Int, val ultimoEsDocente: Boolean)
