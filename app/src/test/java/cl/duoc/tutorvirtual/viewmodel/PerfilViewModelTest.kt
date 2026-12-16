package cl.duoc.tutorvirtual.viewmodel

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.remote.ErrorApi
import cl.duoc.tutorvirtual.data.repository.PreferenciasRepository
import cl.duoc.tutorvirtual.testutil.FakeAuthRepository
import cl.duoc.tutorvirtual.testutil.ReglaMainDispatcher
import cl.duoc.tutorvirtual.testutil.perfilEstudiante
import cl.duoc.tutorvirtual.testutil.perfilProfesor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * DataStore EN MEMORIA para las pruebas: se comporta igual que el real, pero sin archivos.
 * Asi las pruebas son rapidas y no dependen del disco (en Windows el antivirus a veces bloquea los archivos).
 */
class DataStoreEnMemoria : DataStore<Preferences> {
    private val estado = MutableStateFlow(emptyPreferences())
    override val data: Flow<Preferences> = estado
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        val nuevo = transform(estado.value)
        estado.value = nuevo
        return nuevo
    }
}

/** Base para las pruebas que necesitan PreferenciasRepository. */
abstract class ConDataStore {
    protected val preferencias = PreferenciasRepository(DataStoreEnMemoria())
}

class PreferenciasRepositoryTest : ConDataStore() {

    @Test
    fun `guardar sesion, actualizar perfil y cerrar sesion`() = runBlocking {
        assertNull(preferencias.token.first())
        preferencias.guardarSesion("jwt-123", perfilEstudiante)
        assertEquals("jwt-123", preferencias.token.first())
        assertEquals(perfilEstudiante, preferencias.perfil.first())
        assertFalse(preferencias.esProfesor.first())

        preferencias.guardarPerfil(perfilProfesor)
        assertEquals(Rol.ProfesorGuia, preferencias.perfil.first().rol)
        assertNull(preferencias.perfil.first().asignatura)
        assertTrue(preferencias.esProfesor.first())

        preferencias.guardarFoto("/fotos/a.jpg")
        preferencias.cambiarTextoGrande(true)
        preferencias.cambiarRecordatorios(false)
        preferencias.cerrarSesion()
        assertNull(preferencias.token.first())
        assertEquals("", preferencias.perfil.first().nombre)
        // La foto y los ajustes NO se borran al cerrar sesion
        assertEquals("/fotos/a.jpg", preferencias.perfil.first().foto)
        assertTrue(preferencias.ajustes.first().textoGrande)
        assertFalse(preferencias.ajustes.first().recordatorios)
        preferencias.guardarFoto(null)
        assertNull(preferencias.perfil.first().foto)
    }
}

class PerfilViewModelTest : ConDataStore() {
    @get:Rule val regla = ReglaMainDispatcher()

    @Test
    fun `carga el perfil, valida y guarda en el servidor`() {
        val auth = FakeAuthRepository()
        val vm = PerfilViewModel(auth, preferencias)
        assertEquals("Ana Estudiante", vm.estado.value.nombre)
        assertFalse(vm.estado.value.cargando)

        vm.onRutChange("12345678-9")                 // digito verificador malo
        vm.guardar()
        assertNotNull(vm.estado.value.errores.rut)

        vm.onRutChange("12.345.678-5")
        vm.onNombreChange("Ana María Estudiante")
        vm.onAsignaturaChange(Asignatura.TT2)
        vm.onProfesorGuiaChange("Paula Metodóloga")
        vm.guardar()
        assertEquals("Perfil actualizado en el servidor", vm.estado.value.mensaje)
        assertEquals(Asignatura.TT2, auth.perfilFlow.value.asignatura)
        vm.mensajeMostrado()
        assertNull(vm.estado.value.mensaje)
    }

    @Test
    fun `cambio de contrasena valida antes de enviar`() {
        val auth = FakeAuthRepository()
        val vm = PerfilViewModel(auth, preferencias)
        vm.cambiarPassword()
        assertNotNull(vm.estado.value.errorPasswordActual)
        assertNotNull(vm.estado.value.errorPasswordNueva)

        vm.onPasswordActualChange("Alumno2026")
        vm.onPasswordNuevaChange("Nueva2026")
        vm.onPasswordConfirmacionChange("Nueva2026")
        vm.cambiarPassword()
        assertEquals("Contraseña actualizada", vm.estado.value.mensaje)
        assertEquals("", vm.estado.value.passwordNueva)

        auth.falla = ErrorApi.Validacion("La contraseña actual no es correcta")
        vm.onPasswordActualChange("mala")
        vm.onPasswordNuevaChange("Nueva2027")
        vm.onPasswordConfirmacionChange("Nueva2027")
        vm.cambiarPassword()
        assertEquals("La contraseña actual no es correcta", vm.estado.value.mensaje)
    }

    @Test
    fun `un docente no necesita asignatura y puede cerrar sesion`() {
        val auth = FakeAuthRepository(perfilProfesor)
        val vm = PerfilViewModel(auth, preferencias)
        assertEquals(Rol.ProfesorGuia, vm.estado.value.rol)
        vm.onProfesorGuiaChange("")
        assertNull(vm.estado.value.errores.profesorGuia)
        vm.guardar()
        assertFalse(vm.estado.value.errores.hayErrores)
        auth.falla = ErrorApi.SinConexion()
        vm.guardar()
        assertNotNull(vm.estado.value.mensaje)
        vm.avisar("x")
        vm.cambiarTextoGrande(true)
        vm.cambiarRecordatorios(true)
        vm.cerrarSesion()
        assertTrue(auth.sesionCerrada)
    }
}
