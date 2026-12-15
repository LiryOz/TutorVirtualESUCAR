package cl.duoc.tutorvirtual.validation

import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Rol
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuevoUsuarioValidatorTest {

    @Test
    fun `docente valido no necesita asignatura ni profesor guia`() {
        val e = NuevoUsuarioValidator.validar("Carlos Profesor", "12345678-5", "carlos@esucar.cl", "Profe2026",
            Rol.ProfesorGuia, null, "")
        assertFalse(e.hayErrores)
    }

    @Test
    fun `estudiante sin asignatura ni profesor guia tiene errores`() {
        val e = NuevoUsuarioValidator.validar("Pedro Alumno", "12345678-5", "pedro@esucar.cl", "Alumno2026",
            Rol.Estudiante, null, "")
        assertTrue(e.hayErrores)
        assertNotNull(e.asignatura)
        assertNotNull(e.profesorGuia)
    }

    @Test
    fun `estudiante completo es valido`() {
        val e = NuevoUsuarioValidator.validar("Pedro Alumno", "12345678-5", "pedro@esucar.cl", "Alumno2026",
            Rol.Estudiante, Asignatura.TT3, "Carlos Profesor")
        assertFalse(e.hayErrores)
    }

    @Test
    fun `campos vacios o invalidos se marcan`() {
        val e = NuevoUsuarioValidator.validar("", "12345678-0", "correo-malo", "corta", Rol.Visita, null, "")
        assertNotNull(e.nombre)
        assertNotNull(e.rut)
        assertNotNull(e.correo)
        assertNotNull(e.password)
        assertNull(e.asignatura)
    }
}
