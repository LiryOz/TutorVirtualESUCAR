package cl.duoc.tutorvirtual.viewmodel

import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.remote.ErrorApi
import cl.duoc.tutorvirtual.testutil.FakeAuthRepository
import cl.duoc.tutorvirtual.testutil.ReglaMainDispatcher
import cl.duoc.tutorvirtual.testutil.observar
import cl.duoc.tutorvirtual.testutil.perfilEstudiante
import cl.duoc.tutorvirtual.testutil.sinConexion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()

    private val auth = FakeAuthRepository()
    // "by lazy": se crea dentro de cada prueba, cuando la regla ya instalo el hilo principal de prueba
    private val vm by lazy { LoginViewModel(auth) }

    @Test
    fun `no llama al servidor si el formulario es invalido`() {
        vm.iniciarSesion()
        assertNotNull(vm.estado.value.errorCorreo)
        assertNotNull(vm.estado.value.errorPassword)
        assertNull(auth.ultimoLogin)
    }

    @Test
    fun `login correcto marca exito y limpia la contrasena`() {
        vm.onCorreoChange("estudiante@esucar.cl")
        vm.onPasswordChange("Alumno2026")
        vm.iniciarSesion()
        assertEquals("estudiante@esucar.cl" to "Alumno2026", auth.ultimoLogin)
        assertTrue(vm.estado.value.exito)
        assertEquals("", vm.estado.value.password)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun `credenciales malas muestran el mensaje del servidor`() {
        auth.falla = ErrorApi.NoAutorizado("Correo o contraseña incorrectos")
        vm.onCorreoChange("estudiante@esucar.cl")
        vm.onPasswordChange("mala")
        vm.iniciarSesion()
        assertEquals("Correo o contraseña incorrectos", vm.estado.value.error)
        assertFalse(vm.estado.value.exito)
        vm.errorMostrado()
        assertNull(vm.estado.value.error)
    }

    @Test
    fun `configurar la IP del notebook y probar la conexion`() {
        assertEquals("http://10.0.2.2:8080/", vm.estado.value.servidor)
        vm.abrirServidor()
        assertTrue(vm.estado.value.editandoServidor)
        assertEquals("10.0.2.2", vm.estado.value.servidorEscrito)

        vm.onServidorChange("")
        vm.guardarServidor()
        assertNotNull(vm.estado.value.errorServidor)

        // El backend no responde: se guarda igual pero se avisa y el dialogo sigue abierto
        auth.backendResponde = false
        vm.onServidorChange("192.168.1.50")
        vm.guardarServidor()
        assertEquals("http://192.168.1.50:8080/", vm.estado.value.servidor)
        assertNotNull(vm.estado.value.errorServidor)
        assertTrue(vm.estado.value.editandoServidor)

        // Responde: se cierra el dialogo
        auth.backendResponde = true
        vm.guardarServidor()
        assertFalse(vm.estado.value.editandoServidor)
        assertEquals("Conectado a http://192.168.1.50:8080/", vm.estado.value.error)
        vm.abrirServidor(); vm.cerrarServidor()
        assertFalse(vm.estado.value.editandoServidor)
    }

    @Test
    fun `corregir el correo quita el error`() {
        vm.iniciarSesion()
        vm.onCorreoChange("ana@esucar.cl")
        assertNull(vm.estado.value.errorCorreo)
    }
}

class RegistroViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()

    private val auth = FakeAuthRepository()
    private val vm = RegistroViewModel(auth)

    private fun llenar() {
        vm.onNombreChange("Pedro Nuevo")
        vm.onRutChange("20456789-1")
        vm.onCorreoChange("pedro@mail.cl")
        vm.onProfesorGuiaChange("Carlos Profesor")
        vm.onAsignaturaChange(Asignatura.TT2)
        vm.onPasswordChange("Pedro2026")
        vm.onConfirmacionChange("Pedro2026")
    }

    @Test
    fun `formulario vacio marca todos los errores`() {
        vm.registrar()
        val e = vm.estado.value.errores
        assertTrue(e.hayErrores)
        assertNotNull(e.nombre); assertNotNull(e.rut); assertNotNull(e.correo)
        assertNotNull(e.password); assertNotNull(e.asignatura); assertNotNull(e.profesorGuia)
        assertNull(auth.ultimoRegistro)
    }

    @Test
    fun `cambiar la contrasena revalida la confirmacion`() {
        llenar()
        vm.onPasswordChange("Otra2026x")
        assertNotNull(vm.estado.value.errores.confirmacion)
    }

    @Test
    fun `registro valido envia los datos al servidor`() {
        llenar()
        assertEquals(2, vm.estado.value.fortaleza)
        vm.registrar()
        assertTrue(vm.estado.value.exito)
        assertEquals("pedro@mail.cl", auth.ultimoRegistro?.correo)
        assertEquals(Asignatura.TT2, auth.ultimoRegistro?.asignatura)
    }

    @Test
    fun `correo repetido muestra el error del backend`() {
        auth.falla = ErrorApi.Validacion("Ya existe una cuenta con ese correo")
        llenar()
        vm.registrar()
        assertEquals("Ya existe una cuenta con ese correo", vm.estado.value.error)
        vm.errorMostrado()
        assertNull(vm.estado.value.error)
    }
}

class RecuperarViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()

    private val auth = FakeAuthRepository()
    private val vm = RecuperarViewModel(auth)

    @Test
    fun `flujo completo en dos pasos`() {
        vm.enviarCodigo()
        assertNotNull(vm.estado.value.errorCorreo)

        vm.onCorreoChange("estudiante@esucar.cl")
        vm.enviarCodigo()
        assertEquals(PasoRecuperacion.CODIGO, vm.estado.value.paso)
        assertEquals("123456", vm.estado.value.codigoDemo)

        vm.restablecer()
        assertNotNull(vm.estado.value.errorCodigo)

        vm.onCodigoChange("12a34567")   // solo digitos, maximo 6
        assertEquals("123456", vm.estado.value.codigo)
        vm.onPasswordChange("Nueva2026")
        vm.onConfirmacionChange("Nueva2026")
        vm.restablecer()
        assertEquals(PasoRecuperacion.LISTO, vm.estado.value.paso)
    }

    @Test
    fun `sin conexion se queda en el mismo paso con mensaje`() {
        auth.falla = sinConexion
        vm.onCorreoChange("estudiante@esucar.cl")
        vm.enviarCodigo()
        assertEquals(PasoRecuperacion.CORREO, vm.estado.value.paso)
        assertNotNull(vm.estado.value.error)
        vm.errorMostrado()
    }

    @Test
    fun `volver al correo limpia el codigo`() {
        vm.onCorreoChange("estudiante@esucar.cl")
        vm.enviarCodigo()
        vm.volverAlCorreo()
        assertEquals(PasoRecuperacion.CORREO, vm.estado.value.paso)
        assertNull(vm.estado.value.codigoDemo)
    }
}

class SesionViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()

    @Test
    fun `sin token muestra el login y con token la app`() = runTest {
        val token = MutableStateFlow<String?>(null)
        val auth = FakeAuthRepository()
        val vm = SesionViewModel(token, auth)
        observar(vm.estado)
        assertEquals(EstadoSesion.SinSesion, vm.estado.value)

        token.value = "jwt"
        assertEquals(EstadoSesion.ConSesion(perfilEstudiante), vm.estado.value)

        vm.cerrarSesion()
        assertTrue(auth.sesionCerrada)
    }

    @Test
    fun `con sesion guardada refresca el perfil sin romperse si no hay red`() = runTest {
        val auth = FakeAuthRepository().apply { falla = sinConexion }
        SesionViewModel(MutableStateFlow("jwt"), auth)
        assertEquals(1, auth.refrescos)
    }
}
