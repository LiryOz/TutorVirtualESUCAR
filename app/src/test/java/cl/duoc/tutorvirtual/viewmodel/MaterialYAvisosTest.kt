package cl.duoc.tutorvirtual.viewmodel

import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.repository.ArchivoNuevo
import cl.duoc.tutorvirtual.data.repository.ComentarioRepository
import cl.duoc.tutorvirtual.data.repository.HitoRepository
import cl.duoc.tutorvirtual.testutil.FakeAvisoRepository
import cl.duoc.tutorvirtual.testutil.FakeHitoDao
import cl.duoc.tutorvirtual.testutil.FakeMaterialRepository
import cl.duoc.tutorvirtual.testutil.ReglaMainDispatcher
import cl.duoc.tutorvirtual.testutil.aviso
import cl.duoc.tutorvirtual.testutil.observar
import cl.duoc.tutorvirtual.testutil.perfilEstudiante
import cl.duoc.tutorvirtual.testutil.perfilProfesor
import cl.duoc.tutorvirtual.testutil.sinConexion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate

/** Material que el profesor deja en un hito (lo ve el estudiante en el detalle). */
class MaterialDelHitoTest {
    @get:Rule val regla = ReglaMainDispatcher()
    @get:Rule val carpeta = TemporaryFolder()

    private val hitos = HitoRepository(FakeHitoDao())
    private val material = FakeMaterialRepository()
    private val comentarios by lazy { ComentarioRepository(FakeComentarioDao(), carpeta.root) }
    private val pdf = ArchivoNuevo("pauta avance 1.pdf", "application/pdf", ByteArray(10) { 1 })

    private suspend fun crearHito(): Long {
        hitos.guardar(Hito(titulo = "Avance 1", descripcion = "Primer avance", formatoRequerido = "PDF",
            fechaLimite = LocalDate.now().plusDays(5)))
        return hitos.observarHitos().first().first().id
    }

    // Crea el ViewModel del detalle con el perfil indicado
    private fun crear(id: Long, perfil: Perfil) =
        HitoDetalleViewModel(id, hitos, comentarios, MutableStateFlow(perfil), material)

    @Test
    fun `el profesor sube material y lo puede quitar`() = runTest {
        val id = crearHito()
        val vm = crear(id, perfilProfesor)
        observar(vm.estado)
        assertTrue(vm.estado.value.puedeSubirMaterial)

        vm.agregarMaterial(pdf)
        val archivo = vm.estado.value.material.single()
        assertEquals("pauta avance 1.pdf", archivo.nombreArchivo)
        assertEquals("Carlos Profesor", archivo.autorNombre)       // queda quien lo subio
        assertFalse(vm.estado.value.subiendoMaterial)
        assertNotNull(vm.estado.value.borrador.mensaje)

        vm.eliminarMaterial(archivo)
        assertTrue(vm.estado.value.material.isEmpty())
    }

    @Test
    fun `archivos invalidos o ilegibles no se suben`() = runTest {
        val vm = crear(crearHito(), perfilProfesor)
        observar(vm.estado)
        vm.agregarMaterial(null)
        assertEquals("No se pudo leer el archivo", vm.estado.value.borrador.mensaje)
        vm.mensajeMostrado()
        vm.agregarMaterial(ArchivoNuevo("virus.exe", "application/octet-stream", ByteArray(1)))
        assertNotNull(vm.estado.value.borrador.mensaje)
        assertTrue(vm.estado.value.material.isEmpty())
    }

    @Test
    fun `el estudiante ve el material pero no sube ni quita`() = runTest {
        val id = crearHito()
        val subido = material.agregar(id, pdf, "Carlos Profesor")
        val vm = crear(id, perfilEstudiante)
        observar(vm.estado)
        assertFalse(vm.estado.value.puedeSubirMaterial)
        assertEquals(listOf(subido.id), vm.estado.value.material.map { it.id })

        vm.agregarMaterial(pdf)            // no hace nada
        vm.eliminarMaterial(subido)        // no hace nada
        assertEquals(1, vm.estado.value.material.size)
    }

    @Test
    fun `la visita tampoco sube material`() = runTest {
        val visita = Perfil(nombre = "Visita", correo = "visita@esucar.cl", rol = Rol.Visita)
        val vm = crear(crearHito(), visita)
        observar(vm.estado)
        assertFalse(vm.estado.value.puedeSubirMaterial)
    }

    @Test
    fun `la lista de hitos muestra cuantos archivos tiene cada uno`() = runTest {
        val id = crearHito()
        material.agregar(id, pdf, "Carlos Profesor")
        material.agregar(id, pdf, "Carlos Profesor")
        val vm = HitosViewModel(hitos, material = material.observarConteo())
        observar(vm.estado)
        assertEquals(2, vm.estado.value.material[id])
    }
}

/** Avisos masivos del inicio: profesor y admin publican, el estudiante los lee. */
class AvisosViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()

    private val admin = Perfil(nombre = "Jefatura", correo = "admin@esucar.cl", rol = Rol.Administrador)

    private fun crear(repo: FakeAvisoRepository, perfil: Perfil) = AvisosViewModel(repo, MutableStateFlow(perfil))

    @Test
    fun `el estudiante ve los avisos y no puede publicar`() = runTest {
        val repo = FakeAvisoRepository(listOf(aviso(1)))
        val vm = crear(repo, perfilEstudiante)
        observar(vm.estado)
        assertEquals(1, repo.sincronizaciones)                    // se descargan al abrir el inicio
        assertEquals(1, vm.estado.value.avisos.size)
        assertFalse(vm.estado.value.cargando)
        assertFalse(vm.estado.value.puedePublicar)
        assertFalse(vm.estado.value.puedeBorrar(vm.estado.value.avisos.first()))

        vm.abrirFormulario()                                       // no hace nada
        assertFalse(vm.estado.value.formulario.abierto)
    }

    @Test
    fun `el profesor publica un aviso validado`() = runTest {
        val repo = FakeAvisoRepository()
        val vm = crear(repo, perfilProfesor)
        observar(vm.estado)
        assertTrue(vm.estado.value.puedePublicar)

        vm.abrirFormulario()
        assertTrue(vm.estado.value.formulario.abierto)
        vm.publicar()                                              // vacio: errores
        assertTrue(vm.estado.value.formulario.errores.hayErrores)
        assertTrue(repo.avisosFlow.value.isEmpty())

        vm.onTituloChange("Cambio de sala")
        vm.onMensajeChange("La revisión del avance 1 será en la sala 12")
        assertFalse(vm.estado.value.formulario.errores.hayErrores)
        vm.publicar()
        assertFalse(vm.estado.value.formulario.abierto)            // el dialogo se cierra
        assertEquals("Cambio de sala", vm.estado.value.avisos.single().titulo)
        assertEquals("Aviso publicado para los estudiantes", vm.estado.value.mensaje)
        vm.mensajeMostrado()
        assertNull(vm.estado.value.mensaje)
    }

    @Test
    fun `si falla el envio el formulario sigue abierto con el texto`() = runTest {
        val repo = FakeAvisoRepository()
        val vm = crear(repo, perfilProfesor)
        observar(vm.estado)
        vm.abrirFormulario()
        vm.onTituloChange("Cambio de sala")
        vm.onMensajeChange("La revisión del avance 1 será en la sala 12")
        repo.falla = sinConexion
        vm.publicar()
        assertTrue(vm.estado.value.formulario.abierto)
        assertFalse(vm.estado.value.formulario.enviando)
        assertEquals("Cambio de sala", vm.estado.value.formulario.titulo)
        assertNotNull(vm.estado.value.mensaje)
        vm.cerrarFormulario()
        assertFalse(vm.estado.value.formulario.abierto)
    }

    @Test
    fun `el profesor borra solo sus avisos y el admin cualquiera`() = runTest {
        val repo = FakeAvisoRepository(listOf(aviso(1), aviso(2, autorCorreo = "otro@esucar.cl")))
        val profe = crear(repo, perfilProfesor)
        observar(profe.estado)
        val (propio, ajeno) = profe.estado.value.avisos
        assertTrue(profe.estado.value.puedeBorrar(propio))
        assertFalse(profe.estado.value.puedeBorrar(ajeno))
        profe.eliminar(ajeno)                                      // no hace nada
        assertEquals(2, repo.avisosFlow.value.size)
        profe.eliminar(propio)
        assertEquals(listOf(2L), repo.avisosFlow.value.map { it.id })

        val vmAdmin = crear(repo, admin)
        observar(vmAdmin.estado)
        vmAdmin.eliminar(vmAdmin.estado.value.avisos.single())
        assertTrue(repo.avisosFlow.value.isEmpty())
    }

    @Test
    fun `sin conexion se avisa y se puede reintentar`() = runTest {
        val repo = FakeAvisoRepository().apply { falla = sinConexion }
        val vm = crear(repo, perfilEstudiante)
        observar(vm.estado)
        assertTrue(vm.estado.value.sinConexion)

        repo.falla = null
        vm.recargar()
        assertFalse(vm.estado.value.sinConexion)
        assertEquals(2, repo.sincronizaciones)
    }
}
