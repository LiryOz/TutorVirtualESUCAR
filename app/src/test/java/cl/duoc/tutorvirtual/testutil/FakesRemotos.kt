package cl.duoc.tutorvirtual.testutil

import cl.duoc.tutorvirtual.data.local.room.EventoDao
import cl.duoc.tutorvirtual.data.local.room.EventoEntity
import cl.duoc.tutorvirtual.data.local.room.HitoDao
import cl.duoc.tutorvirtual.data.local.room.HitoEntity
import cl.duoc.tutorvirtual.data.local.room.MaterialDao
import cl.duoc.tutorvirtual.data.local.room.MaterialEntity
import cl.duoc.tutorvirtual.data.remote.ActualizarPerfilRequest
import cl.duoc.tutorvirtual.data.remote.AvisoDto
import cl.duoc.tutorvirtual.data.remote.AvisoRequest
import cl.duoc.tutorvirtual.data.remote.CambiarPasswordRequest
import cl.duoc.tutorvirtual.data.remote.CambiarRolRequest
import cl.duoc.tutorvirtual.data.remote.CrearUsuarioRequest
import cl.duoc.tutorvirtual.data.remote.EventoDto
import cl.duoc.tutorvirtual.data.remote.EventoRequest
import cl.duoc.tutorvirtual.data.remote.FeriadoDto
import cl.duoc.tutorvirtual.data.remote.FeriadosApi
import cl.duoc.tutorvirtual.data.remote.LoginRequest
import cl.duoc.tutorvirtual.data.remote.MensajeDto
import cl.duoc.tutorvirtual.data.remote.RecuperarRequest
import cl.duoc.tutorvirtual.data.remote.RecuperarResponse
import cl.duoc.tutorvirtual.data.remote.RegistroRequest
import cl.duoc.tutorvirtual.data.remote.RestablecerRequest
import cl.duoc.tutorvirtual.data.remote.SesionResponse
import cl.duoc.tutorvirtual.data.remote.TutorApi
import cl.duoc.tutorvirtual.data.remote.UsuarioDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Backend falso en memoria: permite probar los repositorios sin servidor. */
class FakeTutorApi : TutorApi {
    var sinRed = false
    val usuario = UsuarioDto(4, "Ana Estudiante", "19876543-0", "estudiante@esucar.cl", "ESTUDIANTE", "TT1", "Carlos Profesor")
    val eventos = mutableListOf(EventoDto(1, "Cierre Académico", null, "2026-12-17", "2026-12-17", "ACADEMICO", "ESUCAR"))
    val usuarios = mutableListOf(usuario, usuario.copy(id = 1, correo = "admin@esucar.cl", rol = "ADMIN"))

    private fun red() { if (sinRed) throw IOException("sin red") }

    override suspend fun salud(): MensajeDto { red(); return MensajeDto("OK") }
    override suspend fun iniciarSesion(body: LoginRequest): SesionResponse { red(); return SesionResponse("jwt-login", usuario) }
    override suspend fun registrar(body: RegistroRequest) = SesionResponse("jwt-registro", usuario.copy(nombre = body.nombre, asignatura = body.asignatura)).also { red() }
    override suspend fun recuperar(body: RecuperarRequest) = RecuperarResponse("ok", "654321").also { red() }
    override suspend fun restablecer(body: RestablecerRequest) = MensajeDto("Contraseña actualizada").also { red() }
    override suspend fun miPerfil(): UsuarioDto { red(); return usuario.copy(rol = "PROFESOR_GUIA") }
    override suspend fun actualizarPerfil(body: ActualizarPerfilRequest) =
        usuario.copy(nombre = body.nombre, rut = body.rut, asignatura = body.asignatura, profesorGuia = body.profesorGuia).also { red() }
    override suspend fun cambiarPassword(body: CambiarPasswordRequest) = MensajeDto("Contraseña actualizada").also { red() }
    override suspend fun listarUsuarios(): List<UsuarioDto> { red(); return usuarios }
    var ultimoCreado: CrearUsuarioRequest? = null
    override suspend fun crearUsuario(body: CrearUsuarioRequest): UsuarioDto {
        red()
        ultimoCreado = body
        return UsuarioDto(50, body.nombre, body.rut, body.correo, body.rol, body.asignatura, body.profesorGuia).also { usuarios += it }
    }
    override suspend fun cambiarRol(id: Long, body: CambiarRolRequest) = usuarios.first { it.id == id }.copy(rol = body.rol).also { red() }
    override suspend fun eliminarUsuario(id: Long) = MensajeDto("ok").also { red(); usuarios.removeAll { it.id == id } }
    override suspend fun listarEventos(): List<EventoDto> { red(); return eventos.toList() }
    override suspend fun crearEvento(body: EventoRequest): EventoDto {
        red()
        return EventoDto(100, body.titulo, body.descripcion, body.fechaInicio, body.fechaFin, body.categoria, "Prof").also { eventos += it }
    }
    override suspend fun actualizarEvento(id: Long, body: EventoRequest) =
        EventoDto(id, body.titulo, body.descripcion, body.fechaInicio, body.fechaFin, body.categoria, "Prof").also { red() }
    override suspend fun eliminarEvento(id: Long) = MensajeDto("ok").also { red(); eventos.removeAll { it.id == id } }

    // Avisos masivos
    val avisos = mutableListOf(AvisoDto(1, "Bienvenida", "Revisen el material de sus hitos", "Carlos Profesor",
        "profesor@esucar.cl", "PROFESOR_GUIA", "2026-12-16T10:15:30.123"))
    override suspend fun listarAvisos(): List<AvisoDto> { red(); return avisos.toList() }
    override suspend fun publicarAviso(body: AvisoRequest): AvisoDto {
        red()
        return AvisoDto(200, body.titulo, body.mensaje, "Carlos Profesor", "profesor@esucar.cl", "PROFESOR_GUIA",
            "2026-12-16T11:00:00").also { avisos += it }
    }
    override suspend fun eliminarAviso(id: Long) = MensajeDto("ok").also { red(); avisos.removeAll { it.id == id } }
}

class FakeFeriadosApi : FeriadosApi {
    var llamadas = 0
    override suspend fun feriadosDeChile(anio: Int): List<FeriadoDto> {
        llamadas++
        return listOf(FeriadoDto("$anio-09-18", "Independencia Nacional"))
    }
}

class FakeEventoDao : EventoDao {
    val datos = MutableStateFlow<List<EventoEntity>>(emptyList())
    override fun observarTodos(): Flow<List<EventoEntity>> = datos
    override suspend fun obtener(id: Long) = datos.value.firstOrNull { it.id == id }
    override suspend fun guardar(evento: EventoEntity) { datos.value = datos.value.filter { it.id != evento.id } + evento }
    override suspend fun guardarTodos(eventos: List<EventoEntity>) { eventos.forEach { guardar(it) } }
    override suspend fun eliminar(id: Long) { datos.value = datos.value.filter { it.id != id } }
    override suspend fun borrarTodo() { datos.value = emptyList() }
}

/** Tabla material_hitos en memoria. */
class FakeMaterialDao : MaterialDao {
    val datos = MutableStateFlow<List<MaterialEntity>>(emptyList())
    private var siguiente = 1L

    override fun observarDe(hitoId: Long): Flow<List<MaterialEntity>> = datos.map { l -> l.filter { it.hitoId == hitoId } }
    override fun observarTodo(): Flow<List<MaterialEntity>> = datos
    override suspend fun contar() = datos.value.size
    override suspend fun insertar(material: MaterialEntity): Long {
        val id = siguiente++
        datos.value = datos.value + material.copy(id = id)
        return id
    }
    override suspend fun eliminar(id: Long) { datos.value = datos.value.filter { it.id != id } }
}

class FakeHitoDao : HitoDao {
    val datos = MutableStateFlow<List<HitoEntity>>(emptyList())
    private var siguiente = 1L
    override fun observarTodos(): Flow<List<HitoEntity>> = datos.map { l -> l.sortedBy { it.fechaLimiteEpochDay } }
    override suspend fun obtenerPorId(id: Long) = datos.value.firstOrNull { it.id == id }
    override suspend fun insertar(hito: HitoEntity): Long {
        val id = if (hito.id == 0L) siguiente++ else hito.id
        datos.value = datos.value + hito.copy(id = id)
        return id
    }
    override suspend fun actualizar(hito: HitoEntity) { datos.value = datos.value.map { if (it.id == hito.id) hito else it } }
    override suspend fun eliminar(hito: HitoEntity) { datos.value = datos.value.filter { it.id != hito.id } }
}
