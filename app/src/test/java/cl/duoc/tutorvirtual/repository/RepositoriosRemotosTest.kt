package cl.duoc.tutorvirtual.repository

import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.CategoriaEvento
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.remote.ErrorApi
import cl.duoc.tutorvirtual.data.repository.AuthRepositoryRemoto
import cl.duoc.tutorvirtual.data.repository.AvisoRepositoryRemoto
import cl.duoc.tutorvirtual.data.repository.CalendarioRepositoryRemoto
import cl.duoc.tutorvirtual.data.repository.DatosNuevoUsuario
import cl.duoc.tutorvirtual.data.repository.DatosRegistro
import cl.duoc.tutorvirtual.data.repository.UsuariosRepositoryRemoto
import cl.duoc.tutorvirtual.testutil.FakeEventoDao
import cl.duoc.tutorvirtual.testutil.FakeFeriadosApi
import cl.duoc.tutorvirtual.testutil.FakeTutorApi
import cl.duoc.tutorvirtual.viewmodel.ConDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.LocalDate

class AuthRepositoryRemotoTest : ConDataStore() {

    private val api = FakeTutorApi()
    private val repo by lazy { AuthRepositoryRemoto(api, preferencias) }

    @Test
    fun `login guarda token y perfil en DataStore`() = runBlocking {
        val p = repo.iniciarSesion(" estudiante@esucar.cl ", "Alumno2026")
        assertEquals(Rol.Estudiante, p.rol)
        assertEquals("jwt-login", preferencias.token.first())
        assertEquals("Ana Estudiante", repo.perfil.first().nombre)
    }

    @Test
    fun `registro, perfil, contrasena y recuperacion`() = runBlocking {
        val p = repo.registrar(DatosRegistro("Pedro", "20456789-1", "p@mail.cl", "Pedro2026", Asignatura.TT2, "Carlos"))
        assertEquals("Pedro", p.nombre)
        assertEquals("jwt-registro", preferencias.token.first())

        val nuevo = repo.actualizarPerfil("Pedro Pablo", "20456789-1", Asignatura.TT3, "Paula")
        assertEquals(Asignatura.TT3, nuevo.asignatura)
        assertEquals("Pedro Pablo", preferencias.perfil.first().nombre)

        assertEquals("Contraseña actualizada", repo.cambiarPassword("a", "b"))
        assertEquals("654321", repo.solicitarRecuperacion("p@mail.cl").codigoDemo)
        assertEquals("Contraseña actualizada", repo.restablecer("p@mail.cl", "654321", "Nueva2026"))

        repo.refrescarPerfil()          // el admin le cambio el rol
        assertEquals(Rol.ProfesorGuia, preferencias.perfil.first().rol)

        repo.cerrarSesion()
        assertNull(preferencias.token.first())
    }

    @Test
    fun `servidor configurable y prueba de conexion`() = runBlocking {
        repo.cambiarServidor("http://192.168.1.50:8080/")
        assertEquals("http://192.168.1.50:8080/", repo.servidor.first())
        repo.probarConexion()                   // el backend falso responde
        api.sinRed = true
        try { repo.probarConexion(); fail() } catch (e: ErrorApi.SinConexion) { }
    }

    @Test
    fun `sin red lanza SinConexion`() = runBlocking {
        api.sinRed = true
        try {
            repo.iniciarSesion("a@a.cl", "x"); fail()
        } catch (e: ErrorApi.SinConexion) {
            assertNull(preferencias.token.first())
        }
    }
}

class CalendarioRepositoryRemotoTest {

    private val api = FakeTutorApi()
    private val feriados = FakeFeriadosApi()
    private val dao = FakeEventoDao()
    private val repo = CalendarioRepositoryRemoto(api, feriados, dao)

    @Test
    fun `sincronizar copia el servidor en Room y CRUD actualiza ambos`() = runBlocking {
        repo.sincronizar()
        assertEquals(listOf("Cierre Académico"), repo.observarEventos().first().map { it.titulo })
        assertEquals("Cierre Académico", repo.obtener(1)?.titulo)

        val nuevo = repo.guardar(EventoCalendario(0, " Reunión ", "  ", LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 20), CategoriaEvento.DOCENTE))
        assertEquals(100L, nuevo.id)
        assertNull(nuevo.descripcion)
        val editado = repo.guardar(nuevo.copy(titulo = "Reunión de tutores"))
        assertEquals("Reunión de tutores", repo.obtener(100)?.titulo)
        assertEquals(editado.id, 100L)

        repo.eliminar(100)
        assertNull(repo.obtener(100))
    }

    @Test
    fun `feriados se piden una vez por anio`() = runBlocking {
        assertEquals("Independencia Nacional", repo.feriados(2026).single().nombre)
        repo.feriados(2026)
        assertEquals(1, feriados.llamadas)
    }

    @Test
    fun `sin red no se borra la copia local`() = runBlocking {
        repo.sincronizar()
        api.sinRed = true
        try { repo.sincronizar(); fail() } catch (e: ErrorApi) { }
        assertEquals(1, repo.observarEventos().first().size)
    }
}

/** Avisos masivos: se leen del backend y se guardan en memoria. */
class AvisoRepositoryRemotoTest {

    private val api = FakeTutorApi()
    private val repo = AvisoRepositoryRemoto(api)

    @Test
    fun `sincronizar, publicar y eliminar avisos`() = runBlocking {
        repo.sincronizar()
        val primero = repo.observarAvisos().first().single()
        assertEquals("Bienvenida", primero.titulo)
        assertEquals(Rol.ProfesorGuia, primero.autorRol)
        assertEquals(10, primero.fecha?.hour)                 // la fecha del servidor se convierte bien

        val nuevo = repo.publicar("  Cambio de sala  ", " Mañana en la sala 12 ")
        assertEquals("Cambio de sala", api.avisos.last().titulo)     // se envia sin espacios de mas
        assertEquals(listOf(nuevo.id, 1L), repo.observarAvisos().first().map { it.id })   // el nuevo primero

        repo.eliminar(1)
        assertEquals(listOf(nuevo.id), repo.observarAvisos().first().map { it.id })
    }

    @Test
    fun `sin red se informa el error y no se pierde la lista`() = runBlocking {
        repo.sincronizar()
        api.sinRed = true
        try { repo.sincronizar(); fail() } catch (e: ErrorApi) { }
        assertEquals(1, repo.observarAvisos().first().size)
    }
}

class UsuariosRepositoryRemotoTest {
    @Test
    fun `listar, cambiar rol y eliminar`() = runBlocking {
        val api = FakeTutorApi()
        val repo = UsuariosRepositoryRemoto(api)
        assertEquals(2, repo.listar().size)
        assertEquals(Rol.ProfesorGuia, repo.cambiarRol(4, Rol.ProfesorGuia).rol)
        repo.eliminar(4)
        assertEquals(1, repo.listar().size)
    }

    @Test
    fun `crear usuario envia el rol y omite datos de estudiante si no corresponde`() = runBlocking {
        val api = FakeTutorApi()
        val repo = UsuariosRepositoryRemoto(api)
        val creado = repo.crear(
            DatosNuevoUsuario(" Carlos Profesor ", "12345678-k", "Carlos@ESUCAR.cl", "Profe2026",
                Rol.ProfesorGuia, Asignatura.TT1, "Alguien")
        )
        assertEquals(Rol.ProfesorGuia, creado.rol)
        val enviado = api.ultimoCreado!!
        assertEquals("PROFESOR_GUIA", enviado.rol)
        assertEquals("Carlos Profesor", enviado.nombre)
        assertEquals("carlos@esucar.cl", enviado.correo)
        assertEquals("12345678-K", enviado.rut)
        assertNull(enviado.asignatura)
        assertNull(enviado.profesorGuia)
        assertEquals(3, repo.listar().size)
    }
}
