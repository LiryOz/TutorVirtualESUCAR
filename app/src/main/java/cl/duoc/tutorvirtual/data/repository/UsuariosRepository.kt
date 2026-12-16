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

/** Administracion de usuarios (solo ADMIN; el backend tambien lo verifica). */
interface UsuariosRepository {
    // Todos los usuarios
    suspend fun listar(): List<UsuarioResumen>
    // Crea un usuario
    suspend fun crear(datos: DatosNuevoUsuario): UsuarioResumen
    // Cambia el rol de un usuario
    suspend fun cambiarRol(id: Long, rol: Rol): UsuarioResumen
    // Borra un usuario
    suspend fun eliminar(id: Long)
}

// Version real: llama al backend
class UsuariosRepositoryRemoto(private val api: TutorApi) : UsuariosRepository {
    // GET /usuarios
    override suspend fun listar() = llamarApi { api.listarUsuarios() }.map { it.aResumen() }
    // POST /usuarios
    override suspend fun crear(datos: DatosNuevoUsuario): UsuarioResumen {
        val esEstudiante = datos.rol == Rol.Estudiante
        val cuerpo = CrearUsuarioRequest(
            nombre = datos.nombre.trim(),
            rut = datos.rut.trim().uppercase(),
            correo = datos.correo.trim().lowercase(),
            password = datos.password,
            rol = datos.rol.codigo,
            // Asignatura y profesor guia solo viajan si es estudiante
            asignatura = if (esEstudiante) datos.asignatura?.name else null,
            profesorGuia = if (esEstudiante) datos.profesorGuia.trim() else null
        )
        return llamarApi { api.crearUsuario(cuerpo) }.aResumen()
    }
    // PUT /usuarios/{id}/rol
    override suspend fun cambiarRol(id: Long, rol: Rol) =
        llamarApi { api.cambiarRol(id, CambiarRolRequest(rol.codigo)) }.aResumen()
    // DELETE /usuarios/{id}
    override suspend fun eliminar(id: Long) { llamarApi { api.eliminarUsuario(id) } }
}
