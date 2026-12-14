package cl.duoc.tutorvirtual.viewmodel

import cl.duoc.tutorvirtual.data.model.CategoriaEvento
import cl.duoc.tutorvirtual.data.model.CategoriaFaq
import cl.duoc.tutorvirtual.data.model.EstadoHito
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.repository.HitoRepository
import cl.duoc.tutorvirtual.testutil.FakeCalendarioRepository
import cl.duoc.tutorvirtual.testutil.FakeHitoDao
import cl.duoc.tutorvirtual.testutil.ReglaMainDispatcher
import cl.duoc.tutorvirtual.testutil.observar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class ViewModelsHitosTest : ConDataStore() {
    @get:Rule val regla = ReglaMainDispatcher()

    private val dao = FakeHitoDao()
    private val repo = HitoRepository(dao)
    private val hoy = LocalDate.now()

    private fun hito(titulo: String, dias: Long, estado: EstadoHito = EstadoHito.EN_DESARROLLO) =
        Hito(titulo = titulo, descripcion = "Descripción del hito", formatoRequerido = "PDF",
            fechaLimite = hoy.plusDays(dias), estado = estado)

    @Test
    fun `lista de hitos, checklist, eliminar y deshacer`() = runTest {
        repo.guardar(hito("Avance 1", 2))
        repo.guardar(hito("Avance 2", 20))
        val vm = HitosViewModel(repo)
        observar(vm.estado)
        assertEquals(2, vm.estado.value.hitos.size)
        assertEquals("Avance 1", vm.estado.value.proximoHito?.titulo)

        val primero = vm.estado.value.hitos.first()
        vm.marcarEntregado(primero, true)
        assertEquals(0.5f, vm.estado.value.progreso)
        vm.marcarEntregado(vm.estado.value.hitos.first(), false)
        assertEquals(0, vm.estado.value.terminados)

        vm.eliminar(primero)
        assertEquals(1, vm.estado.value.hitos.size)
        vm.deshacerEliminar()
        assertEquals(2, vm.estado.value.hitos.size)
        vm.deshacerEliminar()   // sin nada que deshacer

        val aprobado = primero.copy(estado = EstadoHito.APROBADO)
        vm.marcarEntregado(aprobado, false)   // un aprobado no se desmarca
    }

    @Test
    fun `formulario de hito nuevo valida y guarda`() = runTest {
        val vm = HitoFormViewModel(repo, null, flowOf(false), hoy = { hoy })
        vm.guardar()
        assertNotNull(vm.estado.value.errores.titulo)
        vm.mensajeMostrado()

        vm.onTituloChange("Avance 3: Metodología")
        vm.onDescripcionChange("Entregar la metodología completa")
        vm.onFormatoChange("PDF APA 7")
        vm.onFechaChange(hoy.plusDays(10))
        vm.onEstadoChange(EstadoHito.APROBADO)
        assertNotNull(vm.estado.value.errores.estado)          // estudiante no aprueba
        vm.onEstadoChange(EstadoHito.EN_DESARROLLO)
        vm.onFotoChange("/fotos/x.jpg")
        vm.guardar()
        assertTrue(vm.estado.value.guardado)
        assertEquals("/fotos/x.jpg", dao.datos.value.single().fotoEvidencia)
    }

    @Test
    fun `editar un hito existente como profesor`() = runTest {
        val id = repo.guardar(hito("Informe final", 5))
        val vm = HitoFormViewModel(repo, id, flowOf(true), hoy = { hoy })
        assertTrue(vm.estado.value.esEdicion)
        assertEquals("Informe final", vm.estado.value.titulo)
        vm.onEstadoChange(EstadoHito.APROBADO)
        assertNull(vm.estado.value.errores.estado)
        vm.guardar()
        assertEquals(EstadoHito.APROBADO, repo.obtener(id)?.estado)

        val noExiste = HitoFormViewModel(repo, 999, flowOf(false))
        assertNotNull(noExiste.estado.value.mensaje)
    }

    @Test
    fun `inicio combina perfil, hitos y calendario`() = runTest {
        repo.guardar(hito("Vencido", -1))
        val cal = FakeCalendarioRepository(listOf(
            EventoCalendario(1, "Cierre", null, hoy.plusDays(3), hoy.plusDays(3), CategoriaEvento.ACADEMICO)
        ))
        val vm = InicioViewModel(repo, preferencias, cal)
        // DataStore lee el archivo en otro hilo: se espera el primer estado ya cargado
        val estado = vm.estado.first { !it.cargando }
        assertEquals(1, estado.alertas.size)
        assertEquals("Cierre", estado.proximosEventos.single().titulo)
    }

    @Test
    fun `faq y guia`() {
        val faq = FaqViewModel()
        val total = faq.estado.value.resultados.size
        assertTrue(total > 0)
        faq.onCategoriaChange(CategoriaFaq.CITACION)
        assertTrue(faq.estado.value.resultados.all { it.categoria == CategoriaFaq.CITACION })
        faq.onCategoriaChange(CategoriaFaq.CITACION)          // tocarla de nuevo la quita
        assertNull(faq.estado.value.categoria)
        faq.onTextoChange("zzzz-no-existe")
        assertTrue(faq.estado.value.resultados.isEmpty())
        faq.limpiarBusqueda()
        assertEquals(total, faq.estado.value.resultados.size)
        val id = faq.estado.value.resultados.first().id
        faq.alternarPregunta(id); assertEquals(id, faq.estado.value.abiertaId)
        faq.alternarPregunta(id); assertNull(faq.estado.value.abiertaId)

        val guia = GuiaViewModel()
        assertEquals(guia.etapas.value.size, guia.totalEtapas)
        assertNotNull(guia.etapa(1))
        assertNull(guia.etapa(999))
    }
}
