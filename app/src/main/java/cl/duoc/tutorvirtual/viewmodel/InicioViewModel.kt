package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.hitosQueRequierenAviso
import cl.duoc.tutorvirtual.data.model.proximosEventos
import cl.duoc.tutorvirtual.data.repository.CalendarioRepository
import cl.duoc.tutorvirtual.data.repository.HitoRepository
import cl.duoc.tutorvirtual.data.repository.PreferenciasRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

// Estado de la pantalla de inicio
data class InicioUiState(
    val cargando: Boolean = true,
    val perfil: Perfil = Perfil(),
    val resumen: HitosUiState = HitosUiState(),
    val proximosEventos: List<EventoCalendario> = emptyList(),
    val hoy: LocalDate = LocalDate.now()
) {
    /** Hitos que necesitan atencion: vencidos o por vencer en 3 dias. */
    val alertas: List<Hito>
        get() = hitosQueRequierenAviso(resumen.hitos, hoy)
}

/**
 * Junta (combine) el perfil de DataStore, los hitos de Room y el calendario (cache de Room)
 * para el panel de inicio.
 */
class InicioViewModel(
    hitos: HitoRepository,
    preferencias: PreferenciasRepository,
    calendario: CalendarioRepository
) : ViewModel() {

    val estado: StateFlow<InicioUiState> =
        combine(preferencias.perfil, hitos.observarHitos(), calendario.observarEventos()) { perfil, lista, eventos ->
            val hoy = LocalDate.now()
            InicioUiState(
                cargando = false,
                perfil = perfil,
                resumen = HitosUiState(cargando = false, hitos = lista, hoy = hoy),
                proximosEventos = proximosEventos(eventos, hoy),
                hoy = hoy
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUiState())

    init {
        // Actualiza la copia local del calendario; sin internet se usa la que ya hay en Room
        viewModelScope.launch { runCatching { calendario.sincronizar() } }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as TutorApp
                InicioViewModel(app.contenedor.hitoRepository, app.contenedor.preferencias, app.contenedor.calendarioRepository)
            }
        }
    }
}
