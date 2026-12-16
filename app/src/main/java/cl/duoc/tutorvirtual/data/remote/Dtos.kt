package cl.duoc.tutorvirtual.data.remote

import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Aviso
import cl.duoc.tutorvirtual.data.model.CategoriaEvento
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.data.model.Feriado
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.UsuarioResumen
import java.time.LocalDate
import java.time.LocalDateTime

/*
 * DTO = "Data Transfer Object": la forma EXACTA del JSON que viaja por la red.
 * Gson los llena automaticamente. Las fechas viajan como texto "2026-04-24"
 * y se convierten a LocalDate con las funciones aModelo().
 */

// ---------- Autenticacion ----------
data class LoginRequest(val correo: String, val password: String)

// JSON que se envia al registrarse
data class RegistroRequest(
    val nombre: String,
    val rut: String,
    val correo: String,
    val password: String,
    val asignatura: String?,
    val profesorGuia: String?
)

// JSON para pedir el codigo de recuperacion
data class RecuperarRequest(val correo: String)
// Respuesta con el mensaje y el codigo de la demo
data class RecuperarResponse(val mensaje: String, val codigoDemo: String?)
// JSON para cambiar la contrasena con el codigo
data class RestablecerRequest(val correo: String, val codigo: String, val nuevaPassword: String)
// Respuesta del login: token JWT + usuario
data class SesionResponse(val token: String, val usuario: UsuarioDto)
// Respuesta simple con un texto
data class MensajeDto(val mensaje: String)
// Forma del error que manda el backend
data class ErrorDto(val status: Int?, val mensaje: String?, val campos: Map<String, String>?)

// ---------- Usuarios ----------
data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val rut: String,
    val correo: String,
    val rol: String,
    val asignatura: String?,
    val profesorGuia: String?
) {
    // Convierte el usuario del backend en el Perfil de la app
    fun aPerfil(foto: String? = null) = Perfil(
        id = id,
        nombre = nombre,
        rut = rut,
        correo = correo,
        asignatura = Asignatura.desdeCodigo(asignatura),
        profesorGuia = profesorGuia.orEmpty(),
        rol = Rol.desdeCodigo(rol),
        foto = foto
    )

    // Version corta del usuario para la lista del admin
    fun aResumen() = UsuarioResumen(id, nombre, correo, Rol.desdeCodigo(rol))
}

// JSON para guardar el perfil
data class ActualizarPerfilRequest(
    val nombre: String,
    val rut: String,
    val asignatura: String?,
    val profesorGuia: String?
)

// JSON para cambiar la contrasena
data class CambiarPasswordRequest(val passwordActual: String, val nuevaPassword: String)
// JSON para cambiar el rol de un usuario
data class CambiarRolRequest(val rol: String)

/** El ADMIN crea una cuenta eligiendo el rol (POST api/v1/usuarios). */
data class CrearUsuarioRequest(
    val nombre: String,
    val rut: String,
    val correo: String,
    val password: String,
    val rol: String,
    val asignatura: String?,
    val profesorGuia: String?
)

// ---------- Calendario ----------
data class EventoDto(
    val id: Long,
    val titulo: String,
    val descripcion: String?,
    val fechaInicio: String,
    val fechaFin: String,
    val categoria: String,
    val actualizadoPor: String?
) {
    // Convierte el JSON en el modelo (las fechas vienen como texto)
    fun aModelo() = EventoCalendario(
        id = id,
        titulo = titulo,
        descripcion = descripcion,
        fechaInicio = LocalDate.parse(fechaInicio),
        fechaFin = LocalDate.parse(fechaFin),
        categoria = CategoriaEvento.desdeCodigo(categoria),
        actualizadoPor = actualizadoPor
    )
}

// JSON que se envia al crear o editar una actividad
data class EventoRequest(
    val titulo: String,
    val descripcion: String?,
    val fechaInicio: String,
    val fechaFin: String,
    val categoria: String
)

// ---------- Avisos masivos ----------
data class AvisoDto(
    val id: Long,
    val titulo: String,
    val mensaje: String,
    val autorNombre: String?,
    val autorCorreo: String?,
    val autorRol: String?,
    val fecha: String?            // "2026-12-16T10:15:30" (hora del servidor)
) {
    // Convierte el JSON del aviso en el modelo de la app
    fun aModelo() = Aviso(
        id = id,
        titulo = titulo,
        mensaje = mensaje,
        autorNombre = autorNombre.orEmpty(),
        autorCorreo = autorCorreo.orEmpty(),
        autorRol = Rol.desdeCodigo(autorRol),
        // si la fecha viene mal se deja en null en vez de cerrar la app
        fecha = fecha?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
    )
}

// JSON que se envia al publicar un aviso
data class AvisoRequest(val titulo: String, val mensaje: String)

// ---------- API externa: Nager.Date ----------
data class FeriadoDto(val date: String, val localName: String) {
    // Convierte el feriado de la API externa en el modelo
    fun aModelo() = Feriado(LocalDate.parse(date), localName)
}
