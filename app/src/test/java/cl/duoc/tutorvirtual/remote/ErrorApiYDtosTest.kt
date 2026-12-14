package cl.duoc.tutorvirtual.remote

import cl.duoc.tutorvirtual.data.local.room.aEntidad
import cl.duoc.tutorvirtual.data.local.room.aModelo
import cl.duoc.tutorvirtual.data.model.CategoriaEvento
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.remote.ErrorApi
import cl.duoc.tutorvirtual.data.remote.EventoDto
import cl.duoc.tutorvirtual.data.remote.FeriadoDto
import cl.duoc.tutorvirtual.data.remote.UsuarioDto
import cl.duoc.tutorvirtual.data.remote.llamarApi
import cl.duoc.tutorvirtual.data.remote.mensajeUsuario
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.LocalDate

class ErrorApiTest {

    private fun http(codigo: Int, json: String) =
        HttpException(Response.error<Any>(codigo, json.toResponseBody("application/json".toMediaType())))

    @Test
    fun `sin red se traduce a SinConexion`() {
        assertTrue(ErrorApi.desde(IOException("timeout")) is ErrorApi.SinConexion)
    }

    @Test
    fun `cada codigo HTTP tiene su propia excepcion`() {
        val e401 = ErrorApi.desde(http(401, """{"mensaje":"Correo o contraseña incorrectos"}"""))
        assertTrue(e401 is ErrorApi.NoAutorizado)
        assertEquals("Correo o contraseña incorrectos", e401.mensajeUsuario)

        assertTrue(ErrorApi.desde(http(403, "{}")) is ErrorApi.SinPermiso)

        val e400 = ErrorApi.desde(http(400, """{"mensaje":"El RUT no es válido","campos":{"rut":"El RUT no es válido"}}"""))
        assertTrue(e400 is ErrorApi.Validacion)
        assertEquals("El RUT no es válido", (e400 as ErrorApi.Validacion).campos["rut"])

        assertTrue(ErrorApi.desde(http(409, "no-es-json")) is ErrorApi.Validacion)
        assertTrue(ErrorApi.desde(http(500, "{}")) is ErrorApi.Servidor)
        assertTrue(ErrorApi.desde(IllegalStateException()) is ErrorApi.Servidor)
    }

    @Test
    fun `llamarApi envuelve las excepciones`() = runTest {
        try {
            llamarApi<Unit> { throw IOException() }
            fail("Debía lanzar excepción")
        } catch (e: ErrorApi) {
            assertTrue(e is ErrorApi.SinConexion)
            assertTrue(e.mensajeUsuario.contains("WiFi"))
        }
        assertEquals(5, llamarApi { 5 })
    }

    @Test
    fun `mensajeUsuario de una excepcion cualquiera`() {
        assertEquals("boom", RuntimeException("boom").mensajeUsuario)
    }
}

class DtosTest {

    @Test
    fun `usuario del backend se convierte en perfil`() {
        val p = UsuarioDto(3, "Carlos", "17654321-3", "profesor@esucar.cl", "PROFESOR_GUIA", null, null).aPerfil(foto = "f.jpg")
        assertEquals(Rol.ProfesorGuia, p.rol)
        assertNull(p.asignatura)
        assertEquals("f.jpg", p.foto)
        assertEquals(Rol.ProfesorGuia, UsuarioDto(3, "C", "1-9", "c@c.cl", "PROFESOR_GUIA", null, null).aResumen().rol)
    }

    @Test
    fun `evento y feriado convierten las fechas`() {
        val e = EventoDto(1, "Receso", null, "2026-06-22", "2026-07-03", "RECESO", "ESUCAR").aModelo()
        assertEquals(LocalDate.of(2026, 7, 3), e.fechaFin)
        assertEquals(CategoriaEvento.RECESO, e.categoria)
        // ida y vuelta por Room
        assertEquals(e, e.aEntidad().aModelo())
        assertEquals(LocalDate.of(2026, 9, 18), FeriadoDto("2026-09-18", "Independencia Nacional").aModelo().fecha)
    }
}
