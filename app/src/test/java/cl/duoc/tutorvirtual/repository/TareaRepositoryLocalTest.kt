package cl.duoc.tutorvirtual.repository

import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Tarea
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import cl.duoc.tutorvirtual.data.repository.ArchivoNuevo
import cl.duoc.tutorvirtual.data.repository.TareaRepositoryLocal
import cl.duoc.tutorvirtual.testutil.FakeTareaDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

/** Tareas y archivos guardados en el celular: Room (falso) + una carpeta temporal real. */
class TareaRepositoryLocalTest {
    @get:Rule val carpetaTemporal = TemporaryFolder()

    private val dao = FakeTareaDao()
    private val carpeta by lazy { File(carpetaTemporal.root, "material") }
    private val repo by lazy {
        TareaRepositoryLocal(dao, carpeta, abrirAsset = { "%PDF-contenido".byteInputStream() })
    }

    @Test
    fun `tareas iniciales con su PDF, una sola vez`() = runBlocking {
        repo.cargarTareasIniciales()
        val tareas = repo.observarTareas().first()
        assertEquals(2, tareas.size)
        val tt1 = tareas.first { it.asignatura == Asignatura.TT1 }
        assertEquals("Trabajo de Título I", tt1.titulo)
        assertEquals("profesor@esucar.cl", tt1.autorCorreo)
        val pdf = tt1.adjuntos.single()
        assertEquals(TipoAdjunto.PDF, pdf.tipo)
        assertTrue(File(pdf.ruta).exists())                // el PDF quedó guardado en el teléfono

        repo.cargarTareasIniciales()                        // ya hay tareas: no se duplican
        assertEquals(2, repo.observarTareas().first().size)
    }

    @Test
    fun `crear, editar, adjuntar y eliminar`() = runBlocking {
        val t = repo.guardar(Tarea(0, "Material TT3", "Lectura obligatoria", Asignatura.TT3, null, "p@esucar.cl", "Profe"))
        assertTrue(t.id > 0)
        repo.guardar(t.copy(titulo = "Material TT3 v2", fechaEntrega = LocalDate.of(2026, 11, 6)))
        assertEquals("Material TT3 v2", repo.observarTarea(t.id).first()?.titulo)

        val word = repo.agregarAdjunto(t.id, ArchivoNuevo("pauta final.docx", "application/msword", byteArrayOf(1, 2)))
        val foto = repo.agregarAdjunto(t.id, ArchivoNuevo("foto.jpg", "image/jpeg", byteArrayOf(3)))
        assertEquals(TipoAdjunto.WORD, word.tipo)
        assertEquals(TipoAdjunto.IMAGEN, foto.tipo)
        assertEquals(2L, File(word.ruta).length())
        assertFalse(File(word.ruta).name.contains(" "))     // nombre de archivo seguro

        repo.eliminarAdjunto(word)
        assertFalse(File(word.ruta).exists())
        assertEquals(1, repo.observarTarea(t.id).first()?.adjuntos?.size)

        repo.eliminar(t.id)                                  // borra también los archivos
        assertNull(repo.observarTarea(t.id).first())
        assertFalse(File(foto.ruta).exists())
    }

    @Test
    fun `tipo de archivo segun nombre o MIME`() {
        assertEquals(TipoAdjunto.PDF, TareaRepositoryLocal.tipoDe("a.PDF", ""))
        assertEquals(TipoAdjunto.PDF, TareaRepositoryLocal.tipoDe("sin_extension", "application/pdf"))
        assertEquals(TipoAdjunto.WORD, TareaRepositoryLocal.tipoDe("a.doc", ""))
        assertEquals(TipoAdjunto.IMAGEN, TareaRepositoryLocal.tipoDe("a.png", "image/png"))
    }
}
