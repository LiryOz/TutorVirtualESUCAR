package cl.duoc.tutorvirtual.data.model

/**
 * Una etapa del trabajo de titulo (ej.: "Marco teorico").
 * [orientaciones] = el paso a paso que debe seguir el estudiante.
 * [pauta] = criterios de evaluacion simplificados de la etapa (caso 3.2 "Pautas y rubricas").
 */
data class EtapaMetodologica(
    val id: Int,
    val titulo: String,
    val descripcion: String,
    val orientaciones: List<String>,
    val pauta: List<CriterioPauta>
)

/** Un criterio de la rubrica: que se evalua y que se espera para lograrlo. */
data class CriterioPauta(
    val criterio: String,
    val queSeEspera: String
)
