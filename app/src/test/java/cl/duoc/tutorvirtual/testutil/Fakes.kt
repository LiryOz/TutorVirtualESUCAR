package cl.duoc.tutorvirtual.testutil

import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.data.model.Feriado
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.Aviso
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import cl.duoc.tutorvirtual.data.model.UsuarioResumen
import cl.duoc.tutorvirtual.data.remote.ErrorApi
import cl.duoc.tutorvirtual.data.repository.ArchivoNuevo
import cl.duoc.tutorvirtual.data.repository.AuthRepository
import cl.duoc.tutorvirtual.data.repository.CalendarioRepository
import cl.duoc.tutorvirtual.data.repository.DatosRegistro
import cl.duoc.tutorvirtual.data.repository.ResultadoRecuperacion
import cl.duoc.tutorvirtual.data.repository.AvisoRepository
import cl.duoc.tutorvirtual.data.repository.MaterialRepository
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

/** Material de hitos en memoria (reemplaza a Room y a la carpeta del telefono). */
class FakeMaterialRepository : MaterialRepository {
    val archivos = MutableStateFlow<Map<Long, List<Adjunto>>>(emptyMap())   // hitoId -> archivos
    var falla: Throwable? = null
    private var siguienteId = 900L

    override fun observarDe(hitoId: Long): Flow<List<Adjunto>> = archivos.map { it[hitoId].orEmpty() }
    override fun observarConteo(): Flow<Map<Long, Int>> = archivos.map { m -> m.mapValues { it.value.size } }
    override suspend fun agregar(hitoId: Long, archivo: ArchivoNuevo, autorNombre: String): Adjunto {
        falla?.let { throw it }
        val a = Adjunto(siguienteId++, archivo.nombre, archivo.tipoMime, TipoAdjunto.PDF, archivo.bytes.size.toLong(), "x", autorNombre)
        archivos.value = archivos.value + (hitoId to archivos.value[hitoId].orEmpty() + a)
        return a
    }
    override suspend fun eliminar(material: Adjunto) {
        archivos.value = archivos.value.mapValues { (_, l) -> l.filter { it.id != material.id } }
    }
    override suspend fun cargarMaterialInicial(hitos: List<Hito>) = true
}

/** Backend de avisos en memoria. */
class FakeAvisoRepository(avisos: List<Aviso> = emptyList()) : AvisoRepository {
    val avisosFlow = MutableStateFlow(avisos)
    var falla: Throwable? = null
    var sincronizaciones = 0
    private var siguienteId = 100L

    override fun observarAvisos(): Flow<List<Aviso>> = avisosFlow
    override suspend fun sincronizar() {
        sincronizaciones++
        falla?.let { throw it }
    }
    override suspend fun publicar(titulo: String, mensaje: String): Aviso {
        falla?.let { throw it }
        val a = aviso(siguienteId++, titulo = titulo.trim(), mensaje = mensaje.trim())
        avisosFlow.value = listOf(a) + avisosFlow.value
        return a
    }
    override suspend fun eliminar(id: Long) {
        falla?.let { throw it }
        avisosFlow.value = avisosFlow.value.filter { it.id != id }
    }
}

fun aviso(id: Long, autorCorreo: String = "profesor@esucar.cl", titulo: String = "Aviso $id",
          mensaje: String = "Mensaje del aviso $id") =
    Aviso(id, titulo, mensaje, "Carlos Profesor", autorCorreo, Rol.ProfesorGuia, null)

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
