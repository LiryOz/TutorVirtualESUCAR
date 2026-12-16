package cl.duoc.tutorvirtual.data.model

import java.time.LocalDate
import java.time.YearMonth

/** Tipo de actividad del calendario academico (define el color en la app). */
enum class CategoriaEvento(val etiqueta: String) {
    ACADEMICO("Académico"),
    EVALUACION("Evaluación"),
    TRABAJO_TITULO("Trabajo de título"),
    DOCENTE("Docentes"),
    PRACTICA("Práctica"),
    RECESO("Receso");

    companion object {
        // Convierte el texto del backend en la categoria
        fun desdeCodigo(codigo: String?): CategoriaEvento = entries.find { it.name == codigo } ?: ACADEMICO
    }
}

/** Actividad del calendario academico ESUCAR (viene del backend, se guarda en Room). */
data class EventoCalendario(
    val id: Long,
    val titulo: String,
    val descripcion: String?,
    val fechaInicio: LocalDate,
    val fechaFin: LocalDate,
    val categoria: CategoriaEvento,
    val actualizadoPor: String? = null
) {
    val esDeUnDia: Boolean get() = fechaInicio == fechaFin

    /** ¿La actividad esta vigente ese dia? (incluye inicio y termino) */
    fun ocurreEn(fecha: LocalDate): Boolean = !fecha.isBefore(fechaInicio) && !fecha.isAfter(fechaFin)

    /** ¿Toca algun dia de ese mes? */
    fun ocurreEnMes(mes: YearMonth): Boolean =
        !fechaFin.isBefore(mes.atDay(1)) && !fechaInicio.isAfter(mes.atEndOfMonth())
}

/** Feriado nacional obtenido de la API externa publica (Nager.Date). */
data class Feriado(val fecha: LocalDate, val nombre: String)

/*
 * Logica del calendario mensual (Kotlin puro, probada con JUnit).
 */

/**
 * Celdas de la grilla de un mes, semanas de LUNES a DOMINGO.
 * null = casilla vacia antes del dia 1 o despues del ultimo dia.
 * Siempre devuelve un multiplo de 7.
 */
fun celdasDelMes(mes: YearMonth): List<LocalDate?> {
    val vaciasAntes = mes.atDay(1).dayOfWeek.value - 1      // lunes = 1 → 0 vacias
    val dias = (1..mes.lengthOfMonth()).map { mes.atDay(it) }
    val celdas = List<LocalDate?>(vaciasAntes) { null } + dias
    val vaciasDespues = (7 - celdas.size % 7) % 7
    return celdas + List<LocalDate?>(vaciasDespues) { null }
}

/** Actividades vigentes ese dia, las de un solo dia primero. */
fun eventosDelDia(eventos: List<EventoCalendario>, fecha: LocalDate): List<EventoCalendario> =
    eventos.filter { it.ocurreEn(fecha) }
        .sortedWith(compareBy<EventoCalendario>({ !it.esDeUnDia }, { it.fechaInicio }, { it.titulo }))

/** Actividades que tocan el mes, ordenadas por fecha de inicio. */
fun eventosDelMes(eventos: List<EventoCalendario>, mes: YearMonth): List<EventoCalendario> =
    eventos.filter { it.ocurreEnMes(mes) }.sortedWith(compareBy({ it.fechaInicio }, { it.fechaFin }))

/** Proximas actividades desde [hoy] (en curso o futuras). */
fun proximosEventos(eventos: List<EventoCalendario>, hoy: LocalDate, cantidad: Int = 3): List<EventoCalendario> =
    eventos.filter { !it.fechaFin.isBefore(hoy) }.sortedBy { it.fechaInicio }.take(cantidad)
