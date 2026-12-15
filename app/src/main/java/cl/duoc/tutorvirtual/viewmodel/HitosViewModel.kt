package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.EstadoHito
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.repository.HitoRepository
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.ResumenConversacion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Estado de la lista de hitos. */
data class HitosUiState(
    val cargando: Boolean = true,
    val hitos: List<Hito> = emptyList(),
    val hoy: LocalDate = LocalDate.now(),
    val puedeModificar: Boolean = true,     // false para el rol Visita
    val conversaciones: Map<Long, ResumenConversacion> = emptyMap()   // hitoId -> comentarios
) {
    val terminados: Int get() = hitos.count { it.estado.estaTerminado }

    /** Avance entre 0 y 1 (hitos enviados o aprobados / total). */
    val progreso: Float get() = if (hitos.isEmpty()) 0f else terminados.toFloat() / hitos.size

    /** El hito pendiente más cercano a vencer (para la pantalla de inicio). */
    val proximoHito: Hito? get() = hitos.filter { !it.estado.estaTerminado }.minByOrNull { it.fechaLimite }
}

/**
 * ViewModel de "Mis hitos".
 * Observa la tabla de Room: cuando un hito cambia, la lista se actualiza sola.
 */
class HitosViewModel(
    private val repositorio: HitoRepository,
    perfil: Flow<Perfil> = flowOf(Perfil()),
    conversaciones: Flow<Map<Long, ResumenConversacion>> = flowOf(emptyMap())
) : ViewModel() {

    val estado: StateFlow<HitosUiState> =
        combine(repositorio.observarHitos(), perfil, conversaciones) { hitos, p, conv ->
            HitosUiState(cargando = false, hitos = hitos, hoy = LocalDate.now(), puedeModificar = p.rol.puedeModificarDatos, conversaciones = conv)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HitosUiState())

    private var ultimoEliminado: Hito? = null

    /**
     * Checklist: marcar = "Enviado", desmarcar = "En desarrollo".
     * Un hito "Aprobado" no se puede desmarcar desde aquí.
     */
    fun marcarEntregado(hito: Hito, entregado: Boolean) {
        if (hito.estado == EstadoHito.APROBADO) return
        viewModelScope.launch {
            repositorio.cambiarEstado(hito, if (entregado) EstadoHito.ENVIADO else EstadoHito.EN_DESARROLLO)
        }
    }

    fun eliminar(hito: Hito) {
        viewModelScope.launch {
            repositorio.eliminar(hito)
            ultimoEliminado = hito
        }
    }

    fun deshacerEliminar() {
        val hito = ultimoEliminado ?: return
        viewModelScope.launch {
            repositorio.restaurar(hito)
            ultimoEliminado = null
        }
    }

    companion object {
        /** Fábrica: le entrega al ViewModel el repositorio desde TutorApp. */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as TutorApp
                HitosViewModel(
                    app.contenedor.hitoRepository,
                    app.contenedor.preferencias.perfil,
                    app.contenedor.comentarioRepository.observarResumen()
                )
            }
        }
    }
}
