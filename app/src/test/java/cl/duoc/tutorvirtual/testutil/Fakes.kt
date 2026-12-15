package cl.duoc.tutorvirtual.testutil

import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.data.model.Feriado
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.Tarea
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import cl.duoc.tutorvirtual.data.model.UsuarioResumen
import cl.duoc.tutorvirtual.data.remote.ErrorApi
import cl.duoc.tutorvirtual.data.repository.ArchivoNuevo
import cl.duoc.tutorvirtual.data.repository.AuthRepository
import cl.duoc.tutorvirtual.data.repository.CalendarioRepository
import cl.duoc.tutorvirtual.data.repository.DatosRegistro
import cl.duoc.tutorvirtual.data.repository.ResultadoRecuperacion
import cl.duoc.tutorvirtual.data.repository.TareaRepository
import cl.duoc.tutorvirtual.data.repository.DatosNuevoUsuario
import cl.duoc.tutorvirtual.data.repository.UsuariosRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/*
 * Repositorios FALSOS: reemplazan al backend y a Room en las pruebas.
 * Gracias a que los ViewModels dependen de INTERFACES, se pueden intercambiar (polimorfismo).
 * [falla] permite simular errores de red o del servidor.
 */

val perfilEstudiante = Perfil(id = 4, nombre = "Ana Estudiante", rut = "19876543-0", correo = "estudiante@esucar.cl",
    asignatura = Asignatura.TT1, profesorGuia = "Carlos Profesor", rol = Rol.Estudiante)
val perfilProfesor = Perfil(id = 3, nombre = "Carlos Profesor", rut = "17654321-3", correo = "profesor@esucar.cl",
    rol = Rol.ProfesorGuia)

class FakeAuthRepository(inicial: Perfil = perfilEstudiante) : AuthRepository {
    val perfilFlow = MutableStateFlow(inicial)
    override val perfil: Flow<Perfil> = perfilFlow
    val servidorFlow = MutableStateFlow("http://10.0.2.2:8080/")
    override val servidor: Flow<String> = servidorFlow
    var backendResponde = true
    override suspend fun cambiarServidor(url: String) { servidorFlow.value = url }
    override suspend fun probarConexion() { if (!backendResponde) throw ErrorApi.SinConexion() }
    var falla: Throwable? = null
    var ultimoLogin: Pair<String, String>? = null
    var ultimoRegistro: DatosRegistro? = null
    var codigoDemo: String? = "123456"
    var sesionCerrada = false
    var refrescos = 0

    private fun revisar() { falla?.let { throw it } }

    override suspend fun iniciarSesion(correo: String, password: String): Perfil {
        revisar(); ultimoLogin = correo to password; return perfilFlow.value
    }
    override suspend fun registrar(datos: DatosRegistro): Perfil {
        revisar(); ultimoRegistro = datos
        return perfilFlow.value.copy(nombre = datos.nombre).also { perfilFlow.value = it }
    }
    override suspend fun solicitarRecuperacion(correo: String): ResultadoRecuperacion {
        revisar(); return ResultadoRecuperacion("Código generado", codigoDemo)
    }
    override suspend fun restablecer(correo: String, codigo: String, nuevaPassword: String): String {
        revisar(); return "Contraseña actualizada"
    }
    override suspend fun actualizarPerfil(nombre: String, rut: String, asignatura: Asignatura?, profesorGuia: String): Perfil {
        revisar()
        return perfilFlow.value.copy(nombre = nombre, rut = rut.uppercase(), asignatura = asignatura, profesorGuia = profesorGuia)
            .also { perfilFlow.value = it }
    }
    override suspend fun cambiarPassword(actual: String, nueva: String): String { revisar(); return "Contraseña actualizada" }
    override suspend fun refrescarPerfil() { refrescos++; revisar() }
    override suspend fun cerrarSesion() { sesionCerrada = true }
}

class FakeCalendarioRepository(eventos: List<EventoCalendario> = emptyList()) : CalendarioRepository {
    val eventosFlow = MutableStateFlow(eventos)
    var falla: Throwable? = null
    var fallaFeriados: Throwable? = null
    var sincronizaciones = 0
    val feriados = mutableListOf<Feriado>()
    private var siguienteId = 1000L

    override fun observarEventos(): Flow<List<EventoCalendario>> = eventosFlow
    override suspend fun obtener(id: Long) = eventosFlow.value.firstOrNull { it.id == id }
    override suspend fun sincronizar() { sincronizaciones++; falla?.let { throw it } }
    override suspend fun guardar(evento: EventoCalendario): EventoCalendario {
        falla?.let { throw it }
        val guardado = if (evento.id == 0L) evento.copy(id = siguienteId++) else evento
        eventosFlow.value = eventosFlow.value.filter { it.id != guardado.id } + guardado
        return guardado
    }
    override suspend fun eliminar(id: Long) {
        falla?.let { throw it }
        eventosFlow.value = eventosFlow.value.filter { it.id != id }
    }
    override suspend fun feriados(anio: Int): List<Feriado> {
        fallaFeriados?.let { throw it }
        return feriados.filter { it.fecha.year == anio }
    }
}

val adjuntoPdf = Adjunto(1, "Programa Trabajo de Título I.pdf", "application/pdf", TipoAdjunto.PDF, 195_669, "programa.pdf")

fun tarea(id: Long, asignatura: Asignatura = Asignatura.TT1, autorCorreo: String = "profesor@esucar.cl",
          adjuntos: List<Adjunto> = emptyList()) =
    Tarea(id, "Trabajo de Título $id", "Descripción de la tarea $id", asignatura, null, autorCorreo, "Carlos Profesor", adjuntos)

class FakeTareaRepository(tareas: List<Tarea> = emptyList()) : TareaRepository {
    val tareasFlow = MutableStateFlow(tareas)
    var falla: Throwable? = null
    val agregados = mutableListOf<ArchivoNuevo>()
    var iniciales = 0
    private var siguienteId = 500L

    override fun observarTareas(): Flow<List<Tarea>> = tareasFlow
    override fun observarTarea(id: Long): Flow<Tarea?> = tareasFlow.map { l -> l.firstOrNull { it.id == id } }
    override suspend fun guardar(tarea: Tarea): Tarea {
        falla?.let { throw it }
        val t = if (tarea.id == 0L) tarea.copy(id = siguienteId++) else tarea
        tareasFlow.value = tareasFlow.value.filter { it.id != t.id } + t
        return t
    }
    override suspend fun eliminar(id: Long) { tareasFlow.value = tareasFlow.value.filter { it.id != id } }
    override suspend fun agregarAdjunto(tareaId: Long, archivo: ArchivoNuevo): Adjunto {
        falla?.let { throw it }
        agregados += archivo
        val a = Adjunto(900L + agregados.size, archivo.nombre, archivo.tipoMime, TipoAdjunto.PDF, archivo.bytes.size.toLong(), "x")
        tareasFlow.value = tareasFlow.value.map { if (it.id == tareaId) it.copy(adjuntos = it.adjuntos + a) else it }
        return a
    }
    override suspend fun eliminarAdjunto(adjunto: Adjunto) {
        tareasFlow.value = tareasFlow.value.map { t -> t.copy(adjuntos = t.adjuntos.filter { it.id != adjunto.id }) }
    }
    override suspend fun cargarTareasIniciales() { iniciales++ }
}

class FakeUsuariosRepository : UsuariosRepository {
    val usuarios = mutableListOf(
        UsuarioResumen(1, "Jefatura", "admin@esucar.cl", Rol.Administrador),
        UsuarioResumen(4, "Ana Estudiante", "estudiante@esucar.cl", Rol.Estudiante)
    )
    var falla: Throwable? = null
    override suspend fun listar(): List<UsuarioResumen> { falla?.let { throw it }; return usuarios.toList() }
    var creados = 0
    override suspend fun crear(datos: DatosNuevoUsuario): UsuarioResumen {
        falla?.let { throw it }
        creados++
        return UsuarioResumen(100L + creados, datos.nombre, datos.correo, datos.rol).also { usuarios += it }
    }
    override suspend fun cambiarRol(id: Long, rol: Rol): UsuarioResumen {
        falla?.let { throw it }
        val i = usuarios.indexOfFirst { it.id == id }
        usuarios[i] = usuarios[i].copy(rol = rol)
        return usuarios[i]
    }
    override suspend fun eliminar(id: Long) { falla?.let { throw it }; usuarios.removeAll { it.id == id } }
}

val sinConexion = ErrorApi.SinConexion()
