package cl.duoc.tutorvirtual.model

import cl.duoc.tutorvirtual.data.model.Rol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Herencia y polimorfismo de los 4 roles. */
class RolTest {

    @Test
    fun `hay exactamente 4 roles con codigos distintos`() {
        assertEquals(4, Rol.todos.size)
        assertEquals(4, Rol.todos.map { it.codigo }.toSet().size)
    }

    @Test
    fun `desdeCodigo convierte el texto del backend y usa Estudiante por defecto`() {
        assertEquals(Rol.ProfesorGuia, Rol.desdeCodigo("PROFESOR_GUIA"))
        assertEquals(Rol.Estudiante, Rol.desdeCodigo("METODOLOGO"))   // rol eliminado → estudiante
        assertEquals(Rol.Administrador, Rol.desdeCodigo("ADMIN"))
        assertEquals(Rol.Estudiante, Rol.desdeCodigo("ESTUDIANTE"))
        assertEquals(Rol.Visita, Rol.desdeCodigo("VISITA"))
        assertEquals(Rol.Estudiante, Rol.desdeCodigo("DESCONOCIDO"))
        assertEquals(Rol.Estudiante, Rol.desdeCodigo(null))
    }

    @Test
    fun `el estudiante solo consulta`() {
        val r = Rol.Estudiante
        assertFalse(r.puedeEditarCalendario)
        assertFalse(r.puedeSubirMaterial)
        assertFalse(r.puedePublicarAvisos)
        assertFalse(r.puedeAprobarHitos)
        assertFalse(r.puedeAdministrarUsuarios)
        assertFalse(r.puedeBorrarAviso("ana@esucar.cl", "ana@esucar.cl"))
    }

    @Test
    fun `todos los docentes heredan los permisos comunes`() {
        listOf(Rol.ProfesorGuia, Rol.Administrador).forEach { r ->
            assertTrue(r is Rol.Docente)
            assertTrue(r.puedeEditarCalendario)
            assertTrue(r.puedeSubirMaterial)
            assertTrue(r.puedePublicarAvisos)
            assertTrue(r.puedeAprobarHitos)
        }
    }

    @Test
    fun `profesor guia borra solo sus avisos, admin todos`() {
        assertTrue(Rol.ProfesorGuia.puedeBorrarAviso("profesor@esucar.cl", "PROFESOR@esucar.cl"))
        assertFalse(Rol.ProfesorGuia.puedeBorrarAviso("otro@esucar.cl", "profesor@esucar.cl"))
        assertTrue(Rol.Administrador.puedeBorrarAviso("otro@esucar.cl", "admin@esucar.cl"))
    }

    @Test
    fun `la visita solo mira, no modifica nada`() {
        val r = Rol.Visita
        assertFalse(r.puedeModificarDatos)
        assertFalse(r.puedeEditarCalendario)
        assertFalse(r.puedeSubirMaterial)
        assertFalse(r.puedePublicarAvisos)
        assertFalse(r.puedeAprobarHitos)
        assertFalse(r.puedeAdministrarUsuarios)
        assertFalse(r.puedeBorrarAviso("visita@esucar.cl", "visita@esucar.cl"))
        // Los demas roles si pueden modificar sus datos
        assertEquals(listOf(Rol.Visita), Rol.todos.filter { !it.puedeModificarDatos })
    }

    @Test
    fun `solo el administrador administra usuarios`() {
        assertEquals(listOf(Rol.Administrador), Rol.todos.filter { it.puedeAdministrarUsuarios })
    }

    @Test
    fun `cada rol describe sus privilegios`() {
        Rol.todos.forEach { assertTrue(it.describirPrivilegios().isNotBlank()) }
    }
}
