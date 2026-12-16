package cl.duoc.tutorvirtual.viewmodel

import cl.duoc.tutorvirtual.data.local.room.ComentarioDao
import cl.duoc.tutorvirtual.data.local.room.ComentarioEntity
import cl.duoc.tutorvirtual.data.local.room.ResumenComentariosFila
import cl.duoc.tutorvirtual.data.model.CategoriaFaq
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import cl.duoc.tutorvirtual.data.repository.ArchivoNuevo
import cl.duoc.tutorvirtual.data.repository.ComentarioRepository
import cl.duoc.tutorvirtual.data.repository.HitoRepository
import cl.duoc.tutorvirtual.testutil.FakeHitoDao
import cl.duoc.tutorvirtual.testutil.FakeMaterialRepository
import cl.duoc.tutorvirtual.testutil.ReglaMainDispatcher
import cl.duoc.tutorvirtual.testutil.observar
import cl.duoc.tutorvirtual.testutil.perfilEstudiante
import cl.duoc.tutorvirtual.testutil.perfilProfesor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

/** DAO de comentarios en memoria (reemplaza a Room en las pruebas). */
class FakeComentarioDao : ComentarioDao {
    val datos = MutableStateFlow<List<ComentarioEntity>>(emptyList())
    private var siguiente = 1L
    override fun observarDe(hitoId: Long): Flow<List<ComentarioEntity>> =
        datos.map { l -> l.filter { it.hitoId == hitoId }.sortedBy { it.id } }
    override fun observarResumen(): Flow<List<ResumenComentariosFila>> = datos.map { l ->
        l.groupBy { it.hitoId }.map { (id, cs) -> ResumenComentariosFila(id, cs.size, cs.maxBy { it.id }.esDocente) }
    }
    override suspend fun insertar(comentario: ComentarioEntity): Long {
        val id = siguiente++
        datos.value = datos.value + comentario.copy(id = id)
        return id
    }
    override suspend fun eliminar(comentario: ComentarioEntity) {
        datos.value = datos.value.filter { it.id != comentario.id }
    }
}

private val pdf = ArchivoNuevo("avance 1.pdf", "application/pdf", ByteArray(10) { 1 })

class ComentarioRepositoryTest {
    @get:Rule val carpeta = TemporaryFolder()

    @Test
    fun `agrega con archivo, resume la conversacion y elimina el archivo`() = runTest {
        val dao = FakeComentarioDao()
        val repo = ComentarioRepository(dao, File(carpeta.root, "comentarios"))

        val c = repo.agregar(1, perfilEstudiante, "  Subo mi avance  ", pdf)
        assertEquals("Subo mi avance", c.texto)
        assertFalse(c.esDocente)
        assertEquals(TipoAdjunto.PDF, c.adjunto?.tipo)
        val archivo = File(c.adjunto!!.ruta!!)
        assertTrue(archivo.exists())
        assertFalse(archivo.name.contains(" "))     // nombre seguro, sin espacios

        repo.agregar(1, perfilProfesor, "Revisado, bien", ArchivoNuevo("foto.jpg", "image/jpeg", ByteArray(3)))
        val resumen = repo.observarResumen().first()[1L]!!
        assertEquals(2, resumen.cantidad)
        assertTrue(resumen.ultimoEsDocente)

        val lista = repo.observarDe(1).first()
        assertEquals(TipoAdjunto.IMAGEN, lista.last().adjunto?.tipo)
        repo.eliminar(lista.first())
        assertFalse(archivo.exists())
        assertEquals(1, repo.observarDe(1).first().size)
    }

    @Test
    fun `sin nombre usa el correo y un docx queda como Word`() = runTest {
        val repo = ComentarioRepository(FakeComentarioDao(), carpeta.root)
        val c = repo.agregar(2, perfilEstudiante.copy(nombre = ""), "hola",
            ArchivoNuevo("informe.docx", "application/octet-stream", ByteArray(2)))
        assertEquals(perfilEstudiante.correo, c.autorNombre)
        assertEquals(TipoAdjunto.WORD, c.adjunto?.tipo)
    }
}

class HitoDetalleViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()
    @get:Rule val carpeta = TemporaryFolder()

    private val hitos = HitoRepository(FakeHitoDao())
    private val dao = FakeComentarioDao()
    private val comentarios by lazy { ComentarioRepository(dao, carpeta.root) }

    private suspend fun crearHito(): Long {
        hitos.guardar(Hito(titulo = "Avance 1", descripcion = "Primer avance del trabajo", formatoRequerido = "PDF",
            fechaLimite = LocalDate.now().plusDays(5)))
        return hitos.observarHitos().first().first().id
    }

    @Test
    fun `el estudiante comenta con archivo y el borrador se limpia`() = runTest {
        val id = crearHito()
        val vm = HitoDetalleViewModel(id, hitos, comentarios, MutableStateFlow(perfilEstudiante), FakeMaterialRepository())
        observar(vm.estado)
        assertEquals("Avance 1", vm.estado.value.hito?.titulo)
        assertTrue(vm.estado.value.puedeComentar)

        vm.enviar()                                            // vacio: error
        assertNotNull(vm.estado.value.borrador.error)
        vm.onTextoChange("Adjunto mi avance")
        assertNull(vm.estado.value.borrador.error)
        vm.adjuntar(pdf)
        assertNotNull(vm.estado.value.borrador.archivo)
        vm.enviar()
        // El archivo se copia en un hilo de disco (Dispatchers.IO): se espera a que aparezca
        vm.estado.first { it.comentarios.size == 1 }
        assertEquals("", vm.estado.value.borrador.texto)
        assertNull(vm.estado.value.borrador.archivo)

        val mio = vm.estado.value.comentarios.first()
        assertTrue(vm.estado.value.puedeBorrar(mio))
        vm.eliminar(mio)
        vm.estado.first { it.borrador.mensaje != null }       // tambien borra el archivo en Dispatchers.IO
        assertTrue(vm.estado.value.comentarios.isEmpty())
        vm.mensajeMostrado()
        assertNull(vm.estado.value.borrador.mensaje)
    }

    @Test
    fun `archivos invalidos se rechazan y se pueden quitar`() = runTest {
        val vm = HitoDetalleViewModel(crearHito(), hitos, comentarios, MutableStateFlow(perfilEstudiante), FakeMaterialRepository())
        observar(vm.estado)
        vm.adjuntar(null)
        assertNotNull(vm.estado.value.borrador.mensaje)
        vm.mensajeMostrado()
        vm.adjuntar(ArchivoNuevo("virus.exe", "application/octet-stream", ByteArray(1)))
        assertNull(vm.estado.value.borrador.archivo)
        assertNotNull(vm.estado.value.borrador.mensaje)
        vm.adjuntar(pdf)
        vm.quitarArchivo()
        assertNull(vm.estado.value.borrador.archivo)
    }

    @Test
    fun `la visita solo lee y no borra comentarios ajenos`() = runTest {
        val id = crearHito()
        comentarios.agregar(id, perfilProfesor, "Buen trabajo", null)
        val visita = Perfil(nombre = "Visita", correo = "visita@esucar.cl", rol = Rol.Visita)
        val vm = HitoDetalleViewModel(id, hitos, comentarios, MutableStateFlow(visita), FakeMaterialRepository())
        observar(vm.estado)
        assertFalse(vm.estado.value.puedeComentar)
        val ajeno = vm.estado.value.comentarios.first()
        assertFalse(vm.estado.value.puedeBorrar(ajeno))
        vm.eliminar(ajeno)                                     // no hace nada
        assertEquals(1, vm.estado.value.comentarios.size)
    }

    @Test
    fun `el administrador puede borrar comentarios de otros`() = runTest {
        val id = crearHito()
        comentarios.agregar(id, perfilEstudiante, "Duda", null)
        val admin = Perfil(nombre = "Jefatura", correo = "admin@esucar.cl", rol = Rol.Administrador)
        val vm = HitoDetalleViewModel(id, hitos, comentarios, MutableStateFlow(admin), FakeMaterialRepository())
        observar(vm.estado)
        assertTrue(vm.estado.value.puedeBorrar(vm.estado.value.comentarios.first()))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SargentoViewModelTest : ConDataStore() {
    @get:Rule val regla = ReglaMainDispatcher()

    @Test
    fun `saluda, responde, muestra categorias y se reinicia`() = runTest {
        val vm = SargentoViewModel(preferencias)
        advanceUntilIdle()
        assertEquals(1, vm.estado.value.mensajes.size)         // bienvenida
        assertTrue(vm.estado.value.mensajes.first().deBot)

        vm.onTextoChange("   ")
        vm.enviar()                                            // vacio: no envia
        assertEquals(1, vm.estado.value.mensajes.size)

        vm.onTextoChange("¿Cómo cito un libro?")
        vm.enviar()
        assertTrue(vm.estado.value.escribiendo)
        vm.enviar()                                            // mientras escribe no acepta otro
        advanceUntilIdle()
        assertFalse(vm.estado.value.escribiendo)
        assertEquals(3, vm.estado.value.mensajes.size)
        assertEquals("", vm.estado.value.texto)

        vm.onTextoChange("dame una receta de empanadas")
        vm.enviar()
        advanceUntilIdle()
        assertTrue(vm.estado.value.mensajes.last().sinRespuesta)

        vm.elegirCategoria(CategoriaFaq.entries.first())
        advanceUntilIdle()
        val sugerida = vm.estado.value.mensajes.last().sugerencias.first()
        vm.elegirPregunta(sugerida)
        advanceUntilIdle()
        assertEquals(sugerida.pregunta, vm.estado.value.mensajes[vm.estado.value.mensajes.size - 2].texto)

        vm.onTextoChange("x".repeat(300))
        assertEquals(200, vm.estado.value.texto.length)        // limite de caracteres

        vm.reiniciar()
        advanceUntilIdle()
        assertEquals(1, vm.estado.value.mensajes.size)
    }
}
