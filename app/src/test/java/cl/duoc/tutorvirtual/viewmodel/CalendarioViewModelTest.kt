package cl.duoc.tutorvirtual.viewmodel

import cl.duoc.tutorvirtual.data.model.CategoriaEvento
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.data.model.Feriado
import cl.duoc.tutorvirtual.testutil.FakeCalendarioRepository
import cl.duoc.tutorvirtual.testutil.ReglaMainDispatcher
import cl.duoc.tutorvirtual.testutil.observar
import cl.duoc.tutorvirtual.testutil.perfilEstudiante
import cl.duoc.tutorvirtual.testutil.perfilProfesor
import cl.duoc.tutorvirtual.testutil.sinConexion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarioViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()

    private val hoy = LocalDate.of(2026, 12, 13)
    private val examenes = EventoCalendario(1, "Exámenes Semestrales", null, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 11), CategoriaEvento.EVALUACION)
    private val cierre = EventoCalendario(2, "Cierre Académico", null, LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 17), CategoriaEvento.ACADEMICO)
    private val informe = EventoCalendario(3, "Informe Final", null, LocalDate.of(2026, 11, 6), LocalDate.of(2026, 11, 6), CategoriaEvento.TRABAJO_TITULO)

    private fun crear(repo: FakeCalendarioRepository, perfil: cl.duoc.tutorvirtual.data.model.Perfil = perfilEstudiante) =
        CalendarioViewModel(repo, MutableStateFlow(perfil), hoy = { hoy })

    @Test
    fun `abre en el mes actual, sincroniza y filtra por mes y dia`() = runTest {
        val repo = FakeCalendarioRepository(listOf(examenes, cierre, informe))
        val vm = crear(repo)
        observar(vm.estado)
        val s = vm.estado.value
        assertEquals(YearMonth.of(2026, 12), s.mes)
        assertEquals(1, repo.sincronizaciones)
        assertEquals(listOf(1L, 2L), s.eventosDelMes.map { it.id })
        assertTrue(s.eventosDelDia.isEmpty())     // 13-12 no tiene actividades
        assertFalse(s.puedeEditar)                // estudiante

        vm.seleccionar(LocalDate.of(2026, 12, 9))
        assertEquals(listOf(1L), vm.estado.value.eventosDelDia.map { it.id })
        assertEquals(listOf(CategoriaEvento.EVALUACION), vm.estado.value.categoriasDe(LocalDate.of(2026, 12, 9)))
    }

    @Test
    fun `tocar evaluaciones o trabajo de titulo filtra el calendario`() = runTest {
        val vm = crear(FakeCalendarioRepository(listOf(examenes, cierre, informe)))
        observar(vm.estado)

        vm.filtrar(CategoriaEvento.EVALUACION)
        assertEquals(CategoriaEvento.EVALUACION, vm.estado.value.filtro)
        assertEquals(listOf(1L), vm.estado.value.eventosDelMes.map { it.id })
        assertTrue(vm.estado.value.categoriasDe(LocalDate.of(2026, 12, 17)).isEmpty())  // el cierre no se marca
        assertEquals(3, vm.estado.value.eventos.size)                                     // no se borra nada

        vm.filtrar(CategoriaEvento.TRABAJO_TITULO)
        assertTrue(vm.estado.value.eventosDelMes.isEmpty())        // diciembre no tiene trabajo de titulo
        vm.mesAnterior()
        assertEquals(listOf(3L), vm.estado.value.eventosDelMes.map { it.id })

        vm.filtrar(CategoriaEvento.TRABAJO_TITULO)                 // tocar de nuevo quita el filtro
        assertNull(vm.estado.value.filtro)
        vm.filtrar(CategoriaEvento.EVALUACION)
        vm.filtrar(null)                                           // boton "Todas"
        assertNull(vm.estado.value.filtro)
    }

    @Test
    fun `navegar entre meses y volver a hoy`() = runTest {
        val vm = crear(FakeCalendarioRepository(listOf(informe)))
        observar(vm.estado)
        vm.mesAnterior()
        assertEquals(YearMonth.of(2026, 11), vm.estado.value.mes)
        assertEquals(LocalDate.of(2026, 11, 1), vm.estado.value.seleccionado)
        assertEquals(1, vm.estado.value.eventosDelMes.size)
        vm.mesSiguiente(); vm.mesSiguiente()
        assertEquals(YearMonth.of(2027, 1), vm.estado.value.mes)
        vm.irAHoy()
        assertEquals(hoy, vm.estado.value.seleccionado)
    }

    @Test
    fun `los feriados vienen de la API externa y se marcan en el dia`() = runTest {
        val repo = FakeCalendarioRepository().apply { feriados += Feriado(LocalDate.of(2026, 12, 25), "Navidad") }
        val vm = crear(repo)
        observar(vm.estado)
        assertTrue(vm.estado.value.esFeriado(LocalDate.of(2026, 12, 25)))
        vm.seleccionar(LocalDate.of(2026, 12, 25))
        assertEquals("Navidad", vm.estado.value.feriadoDelDia?.nombre)
    }

    @Test
    fun `sin internet se usa la copia local y se avisa`() = runTest {
        val repo = FakeCalendarioRepository(listOf(examenes)).apply { falla = sinConexion; fallaFeriados = sinConexion }
        val vm = crear(repo)
        observar(vm.estado)
        assertNotNull(vm.estado.value.mensaje)
        assertNotNull(vm.estado.value.avisoFeriados)
        assertEquals(1, vm.estado.value.eventosDelMes.size)
        vm.mensajeMostrado()
        assertNull(vm.estado.value.mensaje)
    }

    @Test
    fun `el profesor puede eliminar actividades`() = runTest {
        val repo = FakeCalendarioRepository(listOf(examenes, cierre))
        val vm = crear(repo, perfilProfesor)
        observar(vm.estado)
        assertTrue(vm.estado.value.puedeEditar)
        vm.eliminar(cierre)
        assertEquals(listOf(1L), vm.estado.value.eventos.map { it.id })
        assertEquals("Actividad eliminada", vm.estado.value.mensaje)
    }

    @Test
    fun `error al eliminar se informa`() = runTest {
        val repo = FakeCalendarioRepository(listOf(cierre))
        val vm = crear(repo, perfilProfesor)
        observar(vm.estado)
        repo.falla = sinConexion
        vm.eliminar(cierre)
        assertNotNull(vm.estado.value.mensaje)
        assertEquals(1, vm.estado.value.eventos.size)
    }
}

class EventoFormViewModelTest {
    @get:Rule val regla = ReglaMainDispatcher()

    private val dia = LocalDate.of(2026, 12, 20)

    @Test
    fun `crear actividad valida y guarda`() {
        val repo = FakeCalendarioRepository()
        val vm = EventoFormViewModel(repo, null, dia)
        assertEquals(dia, vm.estado.value.fechaInicio)
        vm.onTituloChange("")
        vm.guardar()
        assertNotNull(vm.estado.value.errores.titulo)
        assertNotNull(vm.estado.value.mensaje)

        vm.onTituloChange("Reunión de tutores")
        vm.onDescripcionChange("Sala 2")
        vm.onCategoriaChange(CategoriaEvento.DOCENTE)
        vm.guardar()
        assertTrue(vm.estado.value.guardado)
        assertEquals(CategoriaEvento.DOCENTE, repo.eventosFlow.value.single().categoria)
    }

    @Test
    fun `mover el inicio despues del termino arrastra el termino`() {
        val vm = EventoFormViewModel(FakeCalendarioRepository(), null, dia)
        vm.onInicioChange(dia.plusDays(3))
        assertEquals(dia.plusDays(3), vm.estado.value.fechaFin)
        vm.onFinChange(dia)
        assertNotNull(vm.estado.value.errores.fechaFin)
    }

    @Test
    fun `editar carga los datos existentes`() {
        val e = EventoCalendario(7, "Receso académico", "Fiestas", dia, dia.plusDays(2), CategoriaEvento.RECESO)
        val vm = EventoFormViewModel(FakeCalendarioRepository(listOf(e)), 7, null)
        assertTrue(vm.estado.value.esEdicion)
        assertEquals("Receso académico", vm.estado.value.titulo)
        assertEquals(CategoriaEvento.RECESO, vm.estado.value.categoria)
        vm.onTituloChange("Receso fiestas patrias")
        vm.guardar()
        assertTrue(vm.estado.value.guardado)
    }

    @Test
    fun `actividad inexistente y error de servidor`() {
        val repo = FakeCalendarioRepository()
        val vm = EventoFormViewModel(repo, 99, null)
        assertNotNull(vm.estado.value.mensaje)
        vm.mensajeMostrado()
        vm.onTituloChange("Algo válido")
        vm.onInicioChange(dia)
        repo.falla = sinConexion
        vm.guardar()
        assertFalse(vm.estado.value.guardado)
        assertNotNull(vm.estado.value.mensaje)
    }
}

