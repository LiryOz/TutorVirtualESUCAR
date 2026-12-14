package cl.duoc.tutorvirtual.validation

import cl.duoc.tutorvirtual.data.model.Asignatura
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AuthValidatorTest {

    @Test
    fun `password nueva exige largo, letra y numero`() {
        assertNotNull(AuthValidator.validarPasswordNueva(""))
        assertNotNull(AuthValidator.validarPasswordNueva("Ab1"))
        assertNotNull(AuthValidator.validarPasswordNueva("soloLetras"))
        assertNotNull(AuthValidator.validarPasswordNueva("12345678"))
        assertNotNull(AuthValidator.validarPasswordNueva("a1".repeat(40)))
        assertNull(AuthValidator.validarPasswordNueva("Alumno2026"))
    }

    @Test
    fun `confirmacion debe coincidir`() {
        assertNotNull(AuthValidator.validarConfirmacion("Alumno2026", ""))
        assertNotNull(AuthValidator.validarConfirmacion("Alumno2026", "Alumno2027"))
        assertNull(AuthValidator.validarConfirmacion("Alumno2026", "Alumno2026"))
    }

    @Test
    fun `codigo de recuperacion de 6 digitos`() {
        assertNotNull(AuthValidator.validarCodigo(""))
        assertNotNull(AuthValidator.validarCodigo("12345"))
        assertNotNull(AuthValidator.validarCodigo("12a456"))
        assertNull(AuthValidator.validarCodigo("123456"))
    }

    @Test
    fun `login solo exige password no vacia y correo valido`() {
        assertNotNull(AuthValidator.validarPasswordLogin(""))
        assertNull(AuthValidator.validarPasswordLogin("x"))
        assertNotNull(AuthValidator.validarCorreo("correo-malo"))
        assertNull(AuthValidator.validarCorreo("ana@esucar.cl"))
    }

    @Test
    fun `fortaleza de la contrasena`() {
        assertEquals(0, AuthValidator.fortaleza("abc"))
        assertEquals(2, AuthValidator.fortaleza("Alumno2026"))
        assertEquals(3, AuthValidator.fortaleza("Alumno2026!"))
    }
}

class EventoValidatorTest {

    private val hoy = LocalDate.of(2026, 12, 13)

    @Test
    fun `titulo obligatorio y con largo`() {
        assertNotNull(EventoValidator.validarTitulo(""))
        assertNotNull(EventoValidator.validarTitulo("ab"))
        assertNotNull(EventoValidator.validarTitulo("x".repeat(121)))
        assertNull(EventoValidator.validarTitulo("Consejo de profesores"))
    }

    @Test
    fun `descripcion opcional con maximo`() {
        assertNull(EventoValidator.validarDescripcion(""))
        assertNotNull(EventoValidator.validarDescripcion("x".repeat(301)))
    }

    @Test
    fun `termino no puede ser anterior al inicio`() {
        assertNotNull(EventoValidator.validarInicio(null))
        assertNotNull(EventoValidator.validarFin(hoy, null))
        assertNotNull(EventoValidator.validarFin(hoy, hoy.minusDays(1)))
        assertNull(EventoValidator.validarFin(hoy, hoy))
        val e = EventoValidator.validarTodo("Receso", "", hoy, hoy.plusDays(5))
        assertFalse(e.hayErrores)
        assertTrue(EventoValidator.validarTodo("", "", null, null).hayErrores)
    }
}

class TareaValidatorTest {

    @Test
    fun `campos de la tarea`() {
        assertNotNull(TareaValidator.validarTitulo("TT1"))
        assertNull(TareaValidator.validarTitulo("Trabajo de Título I"))
        assertNotNull(TareaValidator.validarDescripcion("corta"))
        assertNull(TareaValidator.validarDescripcion("Leer el programa de la asignatura"))
        assertNotNull(TareaValidator.validarAsignatura(null))
        assertFalse(TareaValidator.validarTodo("Trabajo de Título I", "Leer el programa adjunto", Asignatura.TT1).hayErrores)
    }

    @Test
    fun `archivo adjunto valida tamano y formato`() {
        assertNotNull(TareaValidator.validarArchivo("a.pdf", 0))
        assertNotNull(TareaValidator.validarArchivo("a.pdf", TareaValidator.MAX_BYTES_ADJUNTO + 1))
        assertNotNull(TareaValidator.validarArchivo("virus.exe", 100))
        assertNull(TareaValidator.validarArchivo("programa.PDF", 100))
        assertNull(TareaValidator.validarArchivo("pauta.docx", 100))
        assertNull(TareaValidator.validarArchivo("foto.jpg", 100))
    }
}

class ServidorValidatorTest {

    @Test
    fun `completa la direccion del notebook`() {
        assertEquals("http://192.168.1.50:8080/", ServidorValidator.normalizar("192.168.1.50"))
        assertEquals("http://192.168.1.50:9090/", ServidorValidator.normalizar(" 192.168.1.50:9090/ "))
        assertEquals("http://10.0.2.2:8080/", ServidorValidator.normalizar("http://10.0.2.2:8080"))
        assertEquals("https://mi-servidor.cl:443/", ServidorValidator.normalizar("https://mi-servidor.cl"))
    }

    @Test
    fun `rechaza direcciones invalidas`() {
        assertNull(ServidorValidator.normalizar(""))
        assertNull(ServidorValidator.normalizar("192 168 1 50"))
        assertNotNull(ServidorValidator.validar(""))
        assertNotNull(ServidorValidator.validar("192.168.1.50:abc"))
        assertNull(ServidorValidator.validar("192.168.1.50"))
    }
}
