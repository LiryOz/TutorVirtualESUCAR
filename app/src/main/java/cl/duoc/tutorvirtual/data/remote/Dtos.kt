package cl.duoc.tutorvirtual.data.remote

import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.CategoriaEvento
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.data.model.Feriado
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.UsuarioResumen
import java.time.LocalDate

/*
 * DTO = "Data Transfer Object": la forma EXACTA del JSON que viaja por la red.
 * Gson los llena automáticamente. Las fechas viajan como texto "2026-04-24"
 * y se convierten a LocalDate con las funciones aModelo().
 */

// ---------- Autenticación ----------
data class LoginRequest(val correo: String, val password: String)

data class RegistroRequest(
    val nombre: String,
    val rut: String,
    val correo: String,
    val password: String,
    val asignatura: String?,
    val profesorGuia: String?
)

data class RecuperarRequest(val correo: String)
data class RecuperarResponse(val mensaje: String, val codigoDemo: String?)
data class RestablecerRequest(val correo: String, val codigo: String, val nuevaPassword: String)
data class SesionResponse(val token: String, val usuario: UsuarioDto)
data class MensajeDto(val mensaje: String)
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

    fun aResumen() = UsuarioResumen(id, nombre, correo, Rol.desdeCodigo(rol))
}

data class ActualizarPerfilRequest(
    val nombre: String,
    val rut: String,
    val asignatura: String?,
    val profesorGuia: String?
)

data class CambiarPasswordRequest(val passwordActual: String, val nuevaPassword: String)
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

data class EventoRequest(
    val titulo: String,
    val descripcion: String?,
    val fechaInicio: String,
    val fechaFin: String,
    val categoria: String
)

// ---------- API externa: Nager.Date ----------
data class FeriadoDto(val date: String, val localName: String) {
    fun aModelo() = Feriado(LocalDate.parse(date), localName)
}
