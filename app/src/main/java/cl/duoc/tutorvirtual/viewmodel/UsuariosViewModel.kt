package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.UsuarioResumen
import cl.duoc.tutorvirtual.data.remote.mensajeUsuario
import cl.duoc.tutorvirtual.data.repository.UsuariosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UsuariosUiState(
    val cargando: Boolean = true,
    val usuarios: List<UsuarioResumen> = emptyList(),
    val mensaje: String? = null
) {
    /** Cantidad de usuarios por rol (resumen superior). */
    val conteoPorRol: Map<Rol, Int> get() = Rol.todos.associateWith { r -> usuarios.count { it.rol == r } }
}

/** Administración de usuarios: solo el rol Administrador llega a esta pantalla. */
class UsuariosViewModel(private val repositorio: UsuariosRepository) : ViewModel() {

    private val _estado = MutableStateFlow(UsuariosUiState())
    val estado: StateFlow<UsuariosUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true) }
            try {
                val lista = repositorio.listar()
                _estado.update { it.copy(cargando = false, usuarios = lista) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, mensaje = e.mensajeUsuario) }
            }
        }
    }

    fun cambiarRol(usuario: UsuarioResumen, rol: Rol) {
        if (usuario.rol == rol) return
        viewModelScope.launch {
            try {
                val actualizado = repositorio.cambiarRol(usuario.id, rol)
                _estado.update { s ->
                    s.copy(
                        usuarios = s.usuarios.map { if (it.id == actualizado.id) actualizado else it },
                        mensaje = "${actualizado.nombre} ahora es ${actualizado.rol.etiqueta}"
                    )
                }
            } catch (e: Exception) {
                _estado.update { it.copy(mensaje = e.mensajeUsuario) }
            }
        }
    }

    fun eliminar(usuario: UsuarioResumen) {
        viewModelScope.launch {
            try {
                repositorio.eliminar(usuario.id)
                _estado.update { s -> s.copy(usuarios = s.usuarios.filter { it.id != usuario.id }, mensaje = "Usuario eliminado") }
            } catch (e: Exception) {
                _estado.update { it.copy(mensaje = e.mensajeUsuario) }
            }
        }
    }

    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    companion object {
        val Factory = viewModelFactory {
            initializer { UsuariosViewModel((this[APPLICATION_KEY] as TutorApp).contenedor.usuariosRepository) }
        }
    }
}
