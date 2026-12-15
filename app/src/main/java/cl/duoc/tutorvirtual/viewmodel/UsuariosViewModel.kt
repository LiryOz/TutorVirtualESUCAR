package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.UsuarioResumen
import cl.duoc.tutorvirtual.data.remote.mensajeUsuario
import cl.duoc.tutorvirtual.data.repository.DatosNuevoUsuario
import cl.duoc.tutorvirtual.data.repository.UsuariosRepository
import cl.duoc.tutorvirtual.validation.AuthValidator
import cl.duoc.tutorvirtual.validation.NuevoUsuarioErrores
import cl.duoc.tutorvirtual.validation.NuevoUsuarioValidator
import cl.duoc.tutorvirtual.validation.PerfilValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Formulario "Nuevo usuario" (solo ADMIN). */
data class NuevoUsuarioForm(
    val nombre: String = "",
    val rut: String = "",
    val correo: String = "",
    val password: String = "",
    val rol: Rol = Rol.Estudiante,
    val asignatura: Asignatura? = null,
    val profesorGuia: String = "",
    val errores: NuevoUsuarioErrores = NuevoUsuarioErrores(),
    val guardando: Boolean = false
) {
    /** Asignatura y profesor guía solo se piden para estudiantes (dependencia entre campos). */
    val pideDatosEstudiante: Boolean get() = rol == Rol.Estudiante
    val fortaleza: Int get() = AuthValidator.fortaleza(password)
}

data class UsuariosUiState(
    val cargando: Boolean = true,
    val usuarios: List<UsuarioResumen> = emptyList(),
    val mensaje: String? = null,
    /** null = formulario cerrado. */
    val nuevo: NuevoUsuarioForm? = null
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

    // ---------- Crear usuario ----------

    fun abrirNuevo() = _estado.update { it.copy(nuevo = NuevoUsuarioForm()) }

    fun cerrarNuevo() = _estado.update { if (it.nuevo?.guardando == true) it else it.copy(nuevo = null) }

    private fun editarNuevo(cambio: (NuevoUsuarioForm) -> NuevoUsuarioForm) =
        _estado.update { s -> s.nuevo?.let { s.copy(nuevo = cambio(it)) } ?: s }

    fun onNombreChange(v: String) = editarNuevo {
        it.copy(nombre = v, errores = it.errores.copy(nombre = PerfilValidator.validarNombre(v)))
    }

    fun onRutChange(v: String) = editarNuevo {
        it.copy(rut = v, errores = it.errores.copy(rut = PerfilValidator.validarRut(v)))
    }

    fun onCorreoChange(v: String) = editarNuevo {
        it.copy(correo = v, errores = it.errores.copy(correo = AuthValidator.validarCorreo(v)))
    }

    fun onPasswordChange(v: String) = editarNuevo {
        it.copy(password = v, errores = it.errores.copy(password = AuthValidator.validarPasswordNueva(v)))
    }

    /** Al cambiar el rol se limpian los errores de los campos que dejan de aplicar. */
    fun onRolChange(rol: Rol) = editarNuevo {
        it.copy(
            rol = rol,
            errores = it.errores.copy(
                asignatura = if (rol == Rol.Estudiante) it.errores.asignatura else null,
                profesorGuia = if (rol == Rol.Estudiante) it.errores.profesorGuia else null
            )
        )
    }

    fun onAsignaturaChange(v: Asignatura) = editarNuevo {
        it.copy(asignatura = v, errores = it.errores.copy(asignatura = null))
    }

    fun onProfesorGuiaChange(v: String) = editarNuevo {
        it.copy(profesorGuia = v, errores = it.errores.copy(profesorGuia = PerfilValidator.validarProfesorGuia(v, it.rol)))
    }

    fun crearUsuario() {
        val f = _estado.value.nuevo ?: return
        if (f.guardando) return
        val errores = NuevoUsuarioValidator.validar(f.nombre, f.rut, f.correo, f.password, f.rol, f.asignatura, f.profesorGuia)
        if (errores.hayErrores) {
            _estado.update { it.copy(nuevo = f.copy(errores = errores), mensaje = "Revisa los campos marcados en rojo") }
            return
        }
        viewModelScope.launch {
            editarNuevo { it.copy(guardando = true) }
            try {
                val creado = repositorio.crear(
                    DatosNuevoUsuario(f.nombre, f.rut, f.correo, f.password, f.rol, f.asignatura, f.profesorGuia)
                )
                _estado.update { s ->
                    s.copy(
                        usuarios = s.usuarios + creado,
                        nuevo = null,
                        mensaje = "Cuenta creada: ${creado.nombre} (${creado.rol.etiqueta})"
                    )
                }
            } catch (e: Exception) {
                _estado.update { s -> s.copy(nuevo = s.nuevo?.copy(guardando = false), mensaje = e.mensajeUsuario) }
            }
        }
    }

    // ---------- Rol y eliminación ----------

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
