package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.UsuarioResumen
import cl.duoc.tutorvirtual.data.remote.CambiarRolRequest
import cl.duoc.tutorvirtual.data.remote.CrearUsuarioRequest
import cl.duoc.tutorvirtual.data.remote.TutorApi
import cl.duoc.tutorvirtual.data.remote.llamarApi

/** Datos que el ADMIN completa para crear una cuenta (cualquier rol). */
data class DatosNuevoUsuario(
    val nombre: String,
    val rut: String,
    val correo: String,
    val password: String,
    val rol: Rol,
    val asignatura: Asignatura?,
    val profesorGuia: String
)

/** Administración de usuarios (solo ADMIN; el backend también lo verifica). */
interface UsuariosRepository {
    suspend fun listar(): List<UsuarioResumen>
    suspend fun crear(datos: DatosNuevoUsuario): UsuarioResumen
    suspend fun cambiarRol(id: Long, rol: Rol): UsuarioResumen
    suspend fun eliminar(id: Long)
}

class UsuariosRepositoryRemoto(private val api: TutorApi) : UsuariosRepository {
    override suspend fun listar() = llamarApi { api.listarUsuarios() }.map { it.aResumen() }
    override suspend fun crear(datos: DatosNuevoUsuario): UsuarioResumen {
        val esEstudiante = datos.rol == Rol.Estudiante
        val cuerpo = CrearUsuarioRequest(
            nombre = datos.nombre.trim(),
            rut = datos.rut.trim().uppercase(),
            correo = datos.correo.trim().lowercase(),
            password = datos.password,
            rol = datos.rol.codigo,
            // Asignatura y profesor guía solo viajan si es estudiante
            asignatura = if (esEstudiante) datos.asignatura?.name else null,
            profesorGuia = if (esEstudiante) datos.profesorGuia.trim() else null
        )
        return llamarApi { api.crearUsuario(cuerpo) }.aResumen()
    }
    override suspend fun cambiarRol(id: Long, rol: Rol) =
        llamarApi { api.cambiarRol(id, CambiarRolRequest(rol.codigo)) }.aResumen()
    override suspend fun eliminar(id: Long) { llamarApi { api.eliminarUsuario(id) } }
}
