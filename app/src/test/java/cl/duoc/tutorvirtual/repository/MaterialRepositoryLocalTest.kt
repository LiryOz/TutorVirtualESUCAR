package cl.duoc.tutorvirtual.repository

import cl.duoc.tutorvirtual.data.model.EstadoHito
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import cl.duoc.tutorvirtual.data.repository.ArchivoNuevo
import cl.duoc.tutorvirtual.data.repository.MaterialRepositoryLocal
import cl.duoc.tutorvirtual.testutil.FakeMaterialDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

/** Material de los hitos: Room (falso) + una carpeta temporal real. */
class MaterialRepositoryLocalTest {
    @get:Rule val carpetaTemporal = TemporaryFolder()

    private val dao = FakeMaterialDao()
    private val carpeta by lazy { File(carpetaTemporal.root, "material") }
    private val repo by lazy {
        MaterialRepositoryLocal(dao, carpeta, abrirAsset = { "%PDF-contenido".byteInputStream() })
    }

    // Hitos de ejemplo como los que crea la app la primera vez
    private fun hito(id: Long, titulo: String) =
        Hito(id, titulo, "", "PDF", LocalDate.of(2026, 12, 1), EstadoHito.POR_INICIAR)

    private val hitos = listOf(
        hito(1, "Avance 1: Planteamiento del problema"),
        hito(2, "Avance 2: Marco teórico"),
        hito(4, "Informe final")
    )

    @Test
    fun `los PDF de ejemplo quedan en el primer avance y en el informe final, una sola vez`() = runBlocking {
        File(carpeta.apply { mkdirs() }, "archivo_viejo_de_tareas.pdf").writeText("viejo")

        assertTrue(repo.cargarMaterialInicial(hitos))
        val avance1 = repo.observarDe(1).first().single()
        assertEquals("Programa Trabajo de Título I.pdf", avance1.nombreArchivo)
        assertEquals(TipoAdjunto.PDF, avance1.tipo)
        assertEquals("Carlos Profesor", avance1.autorNombre)
        assertTrue(File(avance1.ruta).exists())                      // el PDF quedo en el telefono
        assertEquals("Programa Trabajo de Título II.pdf", repo.observarDe(4).first().single().nombreArchivo)
        assertTrue(repo.observarDe(2).first().isEmpty())
        assertFalse(File(carpeta, "archivo_viejo_de_tareas.pdf").exists())   // se limpia lo viejo

        assertTrue(repo.cargarMaterialInicial(hitos))                // no se duplican
        assertEquals(mapOf(1L to 1, 4L to 1), repo.observarConteo().first())
    }

    @Test
    fun `sin hitos no se marca como listo`() = runBlocking {
        assertFalse(repo.cargarMaterialInicial(emptyList()))
        assertEquals(0, dao.contar())
    }

    @Test
    fun `agregar y quitar material borra tambien el archivo`() = runBlocking {
        val word = repo.agregar(2, ArchivoNuevo("pauta final.docx", "application/msword", byteArrayOf(1, 2)), "Profe")
        val foto = repo.agregar(2, ArchivoNuevo("foto.jpg", "image/jpeg", byteArrayOf(3)), "Profe")
        assertEquals(TipoAdjunto.WORD, word.tipo)
        assertEquals(TipoAdjunto.IMAGEN, foto.tipo)
        assertEquals(2L, File(word.ruta).length())
        assertFalse(File(word.ruta).name.contains(" "))     // nombre de archivo seguro

        repo.eliminar(word)
        assertFalse(File(word.ruta).exists())
        assertEquals(listOf(foto.id), repo.observarDe(2).first().map { it.id })
    }

    @Test
    fun `tipo de archivo segun nombre o MIME`() {
        assertEquals(TipoAdjunto.PDF, MaterialRepositoryLocal.tipoDe("a.PDF", ""))
        assertEquals(TipoAdjunto.PDF, MaterialRepositoryLocal.tipoDe("sin_extension", "application/pdf"))
        assertEquals(TipoAdjunto.WORD, MaterialRepositoryLocal.tipoDe("a.doc", ""))
        assertEquals(TipoAdjunto.IMAGEN, MaterialRepositoryLocal.tipoDe("a.png", "image/png"))
    }
}
