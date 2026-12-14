package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.UsuarioResumen
import cl.duoc.tutorvirtual.data.remote.CambiarRolRequest
import cl.duoc.tutorvirtual.data.remote.TutorApi
import cl.duoc.tutorvirtual.data.remote.llamarApi

/** Administración de usuarios (solo ADMIN; el backend también lo verifica). */
interface UsuariosRepository {
    suspend fun listar(): List<UsuarioResumen>
    suspend fun cambiarRol(id: Long, rol: Rol): UsuarioResumen
    suspend fun eliminar(id: Long)
}

class UsuariosRepositoryRemoto(private val api: TutorApi) : UsuariosRepository {
    override suspend fun listar() = llamarApi { api.listarUsuarios() }.map { it.aResumen() }
    override suspend fun cambiarRol(id: Long, rol: Rol) =
        llamarApi { api.cambiarRol(id, CambiarRolRequest(rol.codigo)) }.aResumen()
    override suspend fun eliminar(id: Long) { llamarApi { api.eliminarUsuario(id) } }
}
