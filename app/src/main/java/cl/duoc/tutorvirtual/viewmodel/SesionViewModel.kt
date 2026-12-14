package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** ¿Hay alguien con la sesión iniciada? Decide si se muestra el login o la app. */
sealed interface EstadoSesion {
    data object Cargando : EstadoSesion
    data object SinSesion : EstadoSesion
    data class ConSesion(val perfil: Perfil) : EstadoSesion
}

class SesionViewModel(
    token: Flow<String?>,
    private val auth: AuthRepository
) : ViewModel() {

    val estado: StateFlow<EstadoSesion> =
        combine(token, auth.perfil) { t, perfil ->
            if (t.isNullOrBlank()) EstadoSesion.SinSesion else EstadoSesion.ConSesion(perfil)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, EstadoSesion.Cargando)

    init {
        // Al abrir la app con sesión guardada, se actualiza el perfil (por si cambió el rol).
        // Si no hay internet no pasa nada: se sigue usando la copia local.
        viewModelScope.launch {
            if (!token.first().isNullOrBlank()) runCatching { auth.refrescarPerfil() }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch { auth.cerrarSesion() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TutorApp).contenedor
                SesionViewModel(c.preferencias.token, c.authRepository)
            }
        }
    }
}
