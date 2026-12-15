package cl.duoc.tutorvirtual.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ComentarioValidatorTest {

    @Test
    fun `sin texto ni archivo es invalido`() {
        assertEquals("Escribe un comentario o adjunta un archivo", ComentarioValidator.validar("   ", tieneArchivo = false))
    }

    @Test
    fun `solo archivo sin texto es valido`() {
        assertNull(ComentarioValidator.validar("", tieneArchivo = true))
    }

    @Test
    fun `texto normal es valido`() {
        assertNull(ComentarioValidator.validar("Profesor, adjunto mi avance del marco teórico", tieneArchivo = false))
    }

    @Test
    fun `texto demasiado largo es invalido`() {
        val largo = "a".repeat(ComentarioValidator.TEXTO_MAX + 1)
        assertNotNull(ComentarioValidator.validar(largo, tieneArchivo = false))
    }

    @Test
    fun `archivo de mas de 10 MB es invalido`() {
        assertNotNull(ComentarioValidator.validarArchivo("avance.pdf", 11L * 1024 * 1024))
    }

    @Test
    fun `archivo pdf pequeno es valido`() {
        assertNull(ComentarioValidator.validarArchivo("avance.pdf", 200_000))
    }
}
