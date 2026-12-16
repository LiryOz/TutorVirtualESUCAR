package cl.duoc.tutorvirtual.data.model

import java.time.LocalDateTime

/**
 * Aviso masivo: mensaje que un profesor o el administrador publica para todos los estudiantes.
 * Viene del backend y se muestra al inicio de la app.
 */
data class Aviso(
    val id: Long,
    val titulo: String,
    val mensaje: String,
    val autorNombre: String,
    val autorCorreo: String,
    val autorRol: Rol,
    val fecha: LocalDateTime?
)
