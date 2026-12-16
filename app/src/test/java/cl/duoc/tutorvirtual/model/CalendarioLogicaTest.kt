package cl.duoc.tutorvirtual.model

import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.CategoriaEvento
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import cl.duoc.tutorvirtual.data.model.celdasDelMes
import cl.duoc.tutorvirtual.data.model.eventosDelDia
import cl.duoc.tutorvirtual.data.model.eventosDelMes
import cl.duoc.tutorvirtual.data.model.proximosEventos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarioLogicaTest {

    private fun ev(id: Long, ini: String, fin: String = ini, titulo: String = "Evento $id") =
        EventoCalendario(id, titulo, null, LocalDate.parse(ini), LocalDate.parse(fin), CategoriaEvento.ACADEMICO)

    @Test
    fun `diciembre 2026 empieza en martes y tiene grilla multiplo de 7`() {
        val celdas = celdasDelMes(YearMonth.of(2026, 12))
        assertNull(celdas[0])                                   // lunes vacio
        assertEquals(LocalDate.of(2026, 12, 1), celdas[1])      // 1 de diciembre = martes
        assertEquals(0, celdas.size % 7)
        assertEquals(31, celdas.count { it != null })
    }

    @Test
    fun `un mes que empieza en lunes no tiene casillas vacias al inicio`() {
        val celdas = celdasDelMes(YearMonth.of(2026, 6))        // 1 de junio de 2026 = lunes
        assertEquals(LocalDate.of(2026, 6, 1), celdas.first())
    }

    @Test
    fun `ocurreEn incluye el primer y el ultimo dia`() {
        val receso = ev(1, "2026-06-22", "2026-07-03")
        assertTrue(receso.ocurreEn(LocalDate.of(2026, 6, 22)))
        assertTrue(receso.ocurreEn(LocalDate.of(2026, 7, 3)))
        assertFalse(receso.ocurreEn(LocalDate.of(2026, 7, 4)))
        assertTrue(receso.ocurreEnMes(YearMonth.of(2026, 7)))
        assertFalse(receso.ocurreEnMes(YearMonth.of(2026, 8)))
    }

    @Test
    fun `eventos del dia muestra primero los de un solo dia`() {
        val largo = ev(1, "2026-03-04", "2026-07-17", "Semestre")
        val corto = ev(2, "2026-04-24", titulo = "Estado de avance")
        val lista = eventosDelDia(listOf(largo, corto), LocalDate.of(2026, 4, 24))
        assertEquals(listOf(2L, 1L), lista.map { it.id })
    }

    @Test
    fun `eventos del mes y proximos eventos`() {
        val eventos = listOf(ev(1, "2026-12-07", "2026-12-11"), ev(2, "2026-11-06"), ev(3, "2026-12-17"))
        assertEquals(listOf(1L, 3L), eventosDelMes(eventos, YearMonth.of(2026, 12)).map { it.id })
        assertEquals(listOf(1L, 3L), proximosEventos(eventos, LocalDate.of(2026, 12, 8)).map { it.id })
    }

    @Test
    fun `tamano legible de un adjunto`() {
        assertEquals("191 KB", Adjunto(1, "a.pdf", "application/pdf", TipoAdjunto.PDF, 195_669).tamanoLegible)
        assertEquals("2.0 MB", Adjunto(1, "a.pdf", "application/pdf", TipoAdjunto.PDF, 2L * 1024 * 1024).tamanoLegible)
        assertEquals("10 B", Adjunto(1, "a.pdf", "application/pdf", TipoAdjunto.PDF, 10).tamanoLegible)
    }

    @Test
    fun `solo PDF e imagen se ven dentro de la app`() {
        assertTrue(TipoAdjunto.PDF.seVeDentroDeLaApp)
        assertTrue(TipoAdjunto.IMAGEN.seVeDentroDeLaApp)
        assertFalse(TipoAdjunto.WORD.seVeDentroDeLaApp)
        assertEquals(TipoAdjunto.WORD, TipoAdjunto.desdeCodigo("WORD"))
    }
}
