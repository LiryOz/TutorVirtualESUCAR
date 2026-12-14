package cl.duoc.tutorvirtual.viewmodel

import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.repository.ArchivoNuevo
import cl.duoc.tutorvirtual.testutil.FakeTareaRepository
import cl.duoc.tutorvirtual.testutil.FakeUsuariosRepository
import cl.duoc.tutorvirtual.testutil.ReglaMainDispatcher
import cl.duoc.tutorvirtual.testutil.adjuntoPdf
import cl.duoc.tutorvirtual.testutil.observar
import cl.duoc.tutorvirtual.testutil.perfilEstudiante
import cl.duoc.tutorvirtual.testutil.perfilProfesor
import cl.duoc.tutorvirtual.testutil.sinConexion
import cl.duoc.tutorvirtual.testutil.tarea
import kotlinx.coroutines.flow.MutableStateFlow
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

class TareasViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()

    private val repo = FakeTareaRepository(listOf(tarea(1, Asignatura.TT1), tarea(2, Asignatura.TT2)))

    @Test
    fun `el estudiante parte viendo su asignatura y puede ver todas`() = runTest {
        val vm = TareasViewModel(repo, MutableStateFlow(perfilEstudiante))
        observar(vm.estado)
        assertEquals(Asignatura.TT1, vm.estado.value.filtro)
        assertEquals(listOf(1L), vm.estado.value.visibles.map { it.id })
        assertFalse(vm.estado.value.puedePublicar)
        vm.elegirFiltro(null)
        assertNull(vm.estado.value.filtro)
        assertEquals(2, vm.estado.value.visibles.size)
        vm.elegirFiltro(Asignatura.TT2)
        assertEquals(listOf(2L), vm.estado.value.visibles.map { it.id })
    }

    @Test
    fun `el profesor puede publicar y ve todas`() = runTest {
        val vm = TareasViewModel(repo, MutableStateFlow(perfilProfesor))
        observar(vm.estado)
        assertTrue(vm.estado.value.puedePublicar)
        assertEquals(2, vm.estado.value.visibles.size)   // profesor sin asignatura → todas
    }
}

class TareaDetalleViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()
    @get:Rule val carpeta = TemporaryFolder()

    private val repo = FakeTareaRepository(listOf(tarea(1, adjuntos = listOf(adjuntoPdf))))

    @Test
    fun `el estudiante solo puede ver y abrir el material`() = runTest {
        val vm = TareaDetalleViewModel(repo, MutableStateFlow(perfilEstudiante), 1)
        observar(vm.estado)
        assertFalse(vm.estado.value.puedeEditar)

        // El archivo no existe en el teléfono → aviso
        vm.abrir(adjuntoPdf)
        assertNull(vm.estado.value.abrir)
        assertNotNull(vm.estado.value.mensaje)
        vm.mensajeMostrado()

        // El archivo existe → se pide abrirlo
        val archivo = carpeta.newFile("programa.pdf")
        vm.abrir(adjuntoPdf.copy(ruta = archivo.absolutePath))
        assertEquals(archivo, vm.estado.value.abrir?.archivo)
        vm.archivoAbierto()
        assertNull(vm.estado.value.abrir)
    }

    @Test
    fun `el profesor autor agrega y quita archivos`() = runTest {
        val vm = TareaDetalleViewModel(repo, MutableStateFlow(perfilProfesor), 1)
        observar(vm.estado)
        assertTrue(vm.estado.value.puedeEditar)

        vm.agregar(ArchivoNuevo("pauta.docx", "application/msword", ByteArray(10)))
        assertEquals(2, vm.estado.value.tarea?.adjuntos?.size)
        assertFalse(vm.estado.value.guardando)

        vm.agregar(ArchivoNuevo("virus.exe", "application/x-msdownload", ByteArray(10)))
        assertEquals(1, repo.agregados.size)                    // el .exe no se guarda
        assertNotNull(vm.estado.value.mensaje)

        vm.eliminarAdjunto(adjuntoPdf)
        assertEquals(1, vm.estado.value.tarea?.adjuntos?.size)
    }

    @Test
    fun `un profesor que no es el autor no puede editar, el admin si`() = runTest {
        val otro = perfilProfesor.copy(correo = "otro@esucar.cl")
        val vm = TareaDetalleViewModel(repo, MutableStateFlow(otro), 1)
        observar(vm.estado)
        assertFalse(vm.estado.value.puedeEditar)

        val admin = MutableStateFlow(Perfil(correo = "admin@esucar.cl", rol = Rol.Administrador))
        val vm2 = TareaDetalleViewModel(repo, admin, 1)
        observar(vm2.estado)
        assertTrue(vm2.estado.value.puedeEditar)
    }

    @Test
    fun `error al guardar y eliminar la tarea`() = runTest {
        val vm = TareaDetalleViewModel(repo, MutableStateFlow(perfilProfesor), 1)
        observar(vm.estado)
        repo.falla = sinConexion
        vm.agregar(ArchivoNuevo("a.pdf", "application/pdf", ByteArray(5)))
        assertEquals("No se pudo guardar el archivo", vm.estado.value.mensaje)

        vm.eliminarTarea()
        assertTrue(vm.estado.value.eliminada)
        vm.avisar("hola")
        assertEquals("hola", vm.estado.value.mensaje)
    }
}

class TareaFormViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()

    @Test
    fun `publicar una tarea nueva`() {
        val repo = FakeTareaRepository()
        val vm = TareaFormViewModel(repo, MutableStateFlow(perfilProfesor), null)
        vm.guardar()
        assertTrue(vm.estado.value.errores.hayErrores)

        vm.onTituloChange("Trabajo de Título I")
        vm.onDescripcionChange("Revisa el programa de la asignatura adjunto")
        vm.onAsignaturaChange(Asignatura.TT1)
        vm.onFechaChange(LocalDate.of(2026, 4, 24))
        vm.guardar()
        assertNotNull(vm.estado.value.guardadaId)
        val guardada = repo.tareasFlow.value.single()
        assertEquals(perfilProfesor.correo, guardada.autorCorreo)
        assertEquals(LocalDate.of(2026, 4, 24), guardada.fechaEntrega)
    }

    @Test
    fun `editar conserva autor y adjuntos`() {
        val repo = FakeTareaRepository(listOf(tarea(1, adjuntos = listOf(adjuntoPdf))))
        val vm = TareaFormViewModel(repo, MutableStateFlow(perfilProfesor.copy(correo = "admin@esucar.cl")), 1)
        assertTrue(vm.estado.value.esEdicion)
        vm.onTituloChange("Trabajo de Título I (actualizado)")
        vm.onFechaChange(null)
        vm.guardar()
        val t = repo.tareasFlow.value.single()
        assertEquals("profesor@esucar.cl", t.autorCorreo)
        assertEquals(1, t.adjuntos.size)
        assertNull(t.fechaEntrega)
    }

    @Test
    fun `tarea inexistente y error al guardar`() {
        val repo = FakeTareaRepository()
        val vm = TareaFormViewModel(repo, MutableStateFlow(perfilProfesor), 77)
        assertNotNull(vm.estado.value.mensaje)
        vm.mensajeMostrado()
        vm.onTituloChange("Título correcto")
        vm.onDescripcionChange("Descripción suficientemente larga")
        vm.onAsignaturaChange(Asignatura.TT3)
        repo.falla = sinConexion
        vm.guardar()
        assertNull(vm.estado.value.guardadaId)
        assertNotNull(vm.estado.value.mensaje)
    }
}

class UsuariosViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()

    @Test
    fun `listar, cambiar rol y eliminar`() {
        val repo = FakeUsuariosRepository()
        val vm = UsuariosViewModel(repo)
        assertEquals(2, vm.estado.value.usuarios.size)
        assertEquals(1, vm.estado.value.conteoPorRol[Rol.Administrador])

        val ana = vm.estado.value.usuarios.first { it.id == 4L }
        vm.cambiarRol(ana, Rol.Estudiante)                     // mismo rol: no hace nada
        assertNull(vm.estado.value.mensaje)
        vm.cambiarRol(ana, Rol.ProfesorGuia)
        assertEquals(Rol.ProfesorGuia, vm.estado.value.usuarios.first { it.id == 4L }.rol)
        assertNotNull(vm.estado.value.mensaje)
        vm.mensajeMostrado()

        vm.eliminar(ana)
        assertEquals(1, vm.estado.value.usuarios.size)
    }

    @Test
    fun `errores del servidor se muestran`() {
        val repo = FakeUsuariosRepository().apply { falla = sinConexion }
        val vm = UsuariosViewModel(repo)
        assertNotNull(vm.estado.value.mensaje)
        val u = repo.usuarios.first()
        vm.cambiarRol(u, Rol.Estudiante)
        vm.eliminar(u)
        assertTrue(vm.estado.value.usuarios.isEmpty())
    }
}
