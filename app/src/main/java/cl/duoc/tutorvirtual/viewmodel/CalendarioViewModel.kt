package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.CategoriaEvento
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.data.model.Feriado
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.celdasDelMes
import cl.duoc.tutorvirtual.data.model.eventosDelDia
import cl.duoc.tutorvirtual.data.model.eventosDelMes
import cl.duoc.tutorvirtual.data.remote.mensajeUsuario
import cl.duoc.tutorvirtual.data.repository.CalendarioRepository
import cl.duoc.tutorvirtual.validation.EventoErrores
import cl.duoc.tutorvirtual.validation.EventoValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/** Parte del estado que controla la propia pantalla (mes visible, día elegido...). */
private data class ControlCalendario(
    val mes: YearMonth,
    val seleccionado: LocalDate,
    val feriados: List<Feriado> = emptyList(),
    val sincronizando: Boolean = false,
    val mensaje: String? = null,
    val avisoFeriados: String? = null
)

data class CalendarioUiState(
    val mes: YearMonth = YearMonth.now(),
    val seleccionado: LocalDate = LocalDate.now(),
    val hoy: LocalDate = LocalDate.now(),
    val eventos: List<EventoCalendario> = emptyList(),
    val feriados: List<Feriado> = emptyList(),
    val puedeEditar: Boolean = false,
    val sincronizando: Boolean = false,
    val mensaje: String? = null,
    val avisoFeriados: String? = null
) {
    val celdas: List<LocalDate?> get() = celdasDelMes(mes)
    val eventosDelMes: List<EventoCalendario> get() = eventosDelMes(eventos, mes)
    val eventosDelDia: List<EventoCalendario> get() = eventosDelDia(eventos, seleccionado)
    val feriadoDelDia: Feriado? get() = feriados.firstOrNull { it.fecha == seleccionado }

    /** Colores (categorías) que se dibujan como puntitos bajo cada día. */
    fun categoriasDe(fecha: LocalDate): List<CategoriaEvento> =
        eventos.filter { it.ocurreEn(fecha) }.map { it.categoria }.distinct().take(3)

    fun esFeriado(fecha: LocalDate): Boolean = feriados.any { it.fecha == fecha }
}

/**
 * Calendario académico mensual (NO es una imagen: se dibuja con los datos).
 * Combina 3 fuentes sin mezclarlas: Room (actividades), perfil (permisos) y API externa (feriados).
 */
class CalendarioViewModel(
    private val repositorio: CalendarioRepository,
    perfil: Flow<Perfil>,
    private val hoy: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val control = MutableStateFlow(ControlCalendario(YearMonth.from(hoy()), hoy()))

    val estado: StateFlow<CalendarioUiState> =
        combine(repositorio.observarEventos(), perfil, control) { eventos, p, c ->
            CalendarioUiState(
                mes = c.mes,
                seleccionado = c.seleccionado,
                hoy = hoy(),
                eventos = eventos,
                feriados = c.feriados,
                puedeEditar = p.rol.puedeEditarCalendario,
                sincronizando = c.sincronizando,
                mensaje = c.mensaje,
                avisoFeriados = c.avisoFeriados
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarioUiState())

    private var anioFeriados: Int? = null

    init {
        sincronizar()
        cargarFeriados(control.value.mes.year)
    }

    fun sincronizar() {
        if (control.value.sincronizando) return
        viewModelScope.launch {
            control.update { it.copy(sincronizando = true) }
            try {
                repositorio.sincronizar()
                control.update { it.copy(sincronizando = false) }
            } catch (e: Exception) {
                control.update { it.copy(sincronizando = false, mensaje = "Sin conexión: mostrando el calendario guardado en el teléfono") }
            }
        }
    }

    fun mesAnterior() = cambiarMes(control.value.mes.minusMonths(1))
    fun mesSiguiente() = cambiarMes(control.value.mes.plusMonths(1))
    fun irAHoy() = control.update { it.copy(mes = YearMonth.from(hoy()), seleccionado = hoy()) }.also { cargarFeriados(hoy().year) }

    fun seleccionar(fecha: LocalDate) = control.update { it.copy(seleccionado = fecha) }

    private fun cambiarMes(nuevo: YearMonth) {
        control.update {
            // Al cambiar de mes se selecciona el día 1 (o hoy, si es el mes actual)
            val dia = if (YearMonth.from(hoy()) == nuevo) hoy() else nuevo.atDay(1)
            it.copy(mes = nuevo, seleccionado = dia)
        }
        cargarFeriados(nuevo.year)
    }

    /** API externa: si falla, el calendario sigue funcionando sin feriados. */
    private fun cargarFeriados(anio: Int) {
        if (anioFeriados == anio) return
        anioFeriados = anio
        viewModelScope.launch {
            try {
                val lista = repositorio.feriados(anio)
                control.update { it.copy(feriados = lista, avisoFeriados = null) }
            } catch (e: Exception) {
                anioFeriados = null
                control.update { it.copy(feriados = emptyList(), avisoFeriados = "Feriados no disponibles sin conexión") }
            }
        }
    }

    fun eliminar(evento: EventoCalendario) {
        viewModelScope.launch {
            try {
                repositorio.eliminar(evento.id)
                control.update { it.copy(mensaje = "Actividad eliminada") }
            } catch (e: Exception) {
                control.update { it.copy(mensaje = e.mensajeUsuario) }
            }
        }
    }

    fun mensajeMostrado() = control.update { it.copy(mensaje = null) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TutorApp).contenedor
                CalendarioViewModel(c.calendarioRepository, c.preferencias.perfil)
            }
        }
    }
}

// =====================================================================================
// Formulario de actividad (solo docentes)
// =====================================================================================

data class EventoFormUiState(
    val id: Long = 0,
    val titulo: String = "",
    val descripcion: String = "",
    val fechaInicio: LocalDate? = null,
    val fechaFin: LocalDate? = null,
    val categoria: CategoriaEvento = CategoriaEvento.ACADEMICO,
    val errores: EventoErrores = EventoErrores(),
    val esEdicion: Boolean = false,
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val guardado: Boolean = false,
    val mensaje: String? = null
)

class EventoFormViewModel(
    private val repositorio: CalendarioRepository,
    eventoId: Long?,
    fechaSugerida: LocalDate?
) : ViewModel() {

    private val _estado = MutableStateFlow(
        EventoFormUiState(esEdicion = eventoId != null, fechaInicio = fechaSugerida, fechaFin = fechaSugerida)
    )
    val estado: StateFlow<EventoFormUiState> = _estado.asStateFlow()

    init {
        if (eventoId != null) viewModelScope.launch {
            _estado.update { it.copy(cargando = true) }
            val e = repositorio.obtener(eventoId)
            _estado.update {
                if (e == null) it.copy(cargando = false, mensaje = "No se encontró la actividad")
                else it.copy(
                    id = e.id, titulo = e.titulo, descripcion = e.descripcion.orEmpty(),
                    fechaInicio = e.fechaInicio, fechaFin = e.fechaFin, categoria = e.categoria, cargando = false
                )
            }
        }
    }

    fun onTituloChange(v: String) = _estado.update {
        it.copy(titulo = v, errores = it.errores.copy(titulo = EventoValidator.validarTitulo(v)))
    }

    fun onDescripcionChange(v: String) = _estado.update {
        it.copy(descripcion = v, errores = it.errores.copy(descripcion = EventoValidator.validarDescripcion(v)))
    }

    /** Si el término queda antes del nuevo inicio, se mueve junto con él. */
    fun onInicioChange(f: LocalDate) = _estado.update {
        val fin = if (it.fechaFin == null || it.fechaFin.isBefore(f)) f else it.fechaFin
        it.copy(fechaInicio = f, fechaFin = fin, errores = it.errores.copy(fechaInicio = null, fechaFin = EventoValidator.validarFin(f, fin)))
    }

    fun onFinChange(f: LocalDate) = _estado.update {
        it.copy(fechaFin = f, errores = it.errores.copy(fechaFin = EventoValidator.validarFin(it.fechaInicio, f)))
    }

    fun onCategoriaChange(c: CategoriaEvento) = _estado.update { it.copy(categoria = c) }

    fun guardar() {
        val s = _estado.value
        if (s.guardando) return
        val errores = EventoValidator.validarTodo(s.titulo, s.descripcion, s.fechaInicio, s.fechaFin)
        if (errores.hayErrores) {
            _estado.update { it.copy(errores = errores, mensaje = "Revisa los campos marcados en rojo") }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true) }
            try {
                repositorio.guardar(
                    EventoCalendario(s.id, s.titulo, s.descripcion.ifBlank { null }, s.fechaInicio!!, s.fechaFin!!, s.categoria)
                )
                _estado.update { it.copy(guardando = false, guardado = true) }
            } catch (e: Exception) {
                _estado.update { it.copy(guardando = false, mensaje = e.mensajeUsuario) }
            }
        }
    }

    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    companion object {
        fun factory(eventoId: Long?, fecha: LocalDate?) = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TutorApp).contenedor
                EventoFormViewModel(c.calendarioRepository, eventoId, fecha)
            }
        }
    }
}
