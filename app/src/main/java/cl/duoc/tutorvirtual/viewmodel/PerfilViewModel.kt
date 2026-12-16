package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.Ajustes
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.remote.mensajeUsuario
import cl.duoc.tutorvirtual.data.repository.AuthRepository
import cl.duoc.tutorvirtual.data.repository.PreferenciasRepository
import cl.duoc.tutorvirtual.nativo.GestorFotos
import cl.duoc.tutorvirtual.validation.AuthValidator
import cl.duoc.tutorvirtual.validation.PerfilErrores
import cl.duoc.tutorvirtual.validation.PerfilValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Estado de la pantalla de perfil y ajustes
data class PerfilUiState(
    val nombre: String = "",
    val rut: String = "",
    val correo: String = "",
    val asignatura: Asignatura? = null,
    val profesorGuia: String = "",
    val rol: Rol = Rol.Estudiante,
    val errores: PerfilErrores = PerfilErrores(),
    val cargando: Boolean = true,
    val guardando: Boolean = false,
    val mensaje: String? = null,
    // Cambio de contraseña
    val passwordActual: String = "",
    val passwordNueva: String = "",
    val passwordConfirmacion: String = "",
    val errorPasswordActual: String? = null,
    val errorPasswordNueva: String? = null,
    val errorPasswordConfirmacion: String? = null,
    val cambiandoPassword: Boolean = false
)

/**
 * Modificacion del perfil: se guarda en Spring Boot (PUT /usuarios/me) y se copia en DataStore.
 * La foto y los ajustes son solo locales (no viajan al servidor).
 */
class PerfilViewModel(
    private val auth: AuthRepository,
    private val preferencias: PreferenciasRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    val ajustes: StateFlow<Ajustes> = preferencias.ajustes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Ajustes())

    val foto: StateFlow<String?> = preferencias.perfil.map { it.foto }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            val p = auth.perfil.first()
            _estado.update {
                it.copy(
                    nombre = p.nombre, rut = p.rut, correo = p.correo,
                    asignatura = p.asignatura, profesorGuia = p.profesorGuia,
                    rol = p.rol, cargando = false
                )
            }
        }
    }

    // Cambia el nombre y lo valida
    fun onNombreChange(v: String) = _estado.update {
        it.copy(nombre = v, errores = it.errores.copy(nombre = PerfilValidator.validarNombre(v)))
    }

    // Cambia el RUT y lo valida
    fun onRutChange(v: String) = _estado.update {
        it.copy(rut = v, errores = it.errores.copy(rut = PerfilValidator.validarRut(v)))
    }

    // Guarda la asignatura elegida
    fun onAsignaturaChange(v: Asignatura) = _estado.update {
        it.copy(asignatura = v, errores = it.errores.copy(asignatura = null))
    }

    // Cambia el profesor guia
    fun onProfesorGuiaChange(v: String) = _estado.update {
        it.copy(profesorGuia = v, errores = it.errores.copy(profesorGuia = PerfilValidator.validarProfesorGuia(v, it.rol)))
    }

    // Valida y guarda el perfil en el backend
    fun guardar() {
        val s = _estado.value
        if (s.guardando || !s.rol.puedeModificarDatos) return   // la Visita no modifica nada
        // El correo no se edita (identifica la cuenta), por eso se valida solo lo editable
        val errores = PerfilValidator.validarTodo(s.nombre, s.rut, s.correo, s.asignatura, s.profesorGuia, s.rol)
            .copy(correo = null)
        if (errores.hayErrores) {
            _estado.update { it.copy(errores = errores, mensaje = "Revisa los campos marcados en rojo") }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(errores = errores, guardando = true) }
            try {
                val p = auth.actualizarPerfil(s.nombre, s.rut, s.asignatura, s.profesorGuia)
                _estado.update { it.copy(guardando = false, rut = p.rut, mensaje = "Perfil actualizado en el servidor") }
            } catch (e: Exception) {
                _estado.update { it.copy(guardando = false, mensaje = e.mensajeUsuario) }
            }
        }
    }

    // ---------- Contraseña ----------

    // Cambia la contrasena actual escrita
    fun onPasswordActualChange(v: String) = _estado.update { it.copy(passwordActual = v, errorPasswordActual = null) }

    // Cambia la nueva contrasena y la valida
    fun onPasswordNuevaChange(v: String) = _estado.update {
        it.copy(passwordNueva = v, errorPasswordNueva = AuthValidator.validarPasswordNueva(v))
    }

    // Revisa que la confirmacion sea igual
    fun onPasswordConfirmacionChange(v: String) = _estado.update {
        it.copy(passwordConfirmacion = v, errorPasswordConfirmacion = AuthValidator.validarConfirmacion(it.passwordNueva, v))
    }

    // Valida y envia el cambio de contrasena
    fun cambiarPassword() {
        val s = _estado.value
        if (s.cambiandoPassword || !s.rol.puedeModificarDatos) return
        val eActual = AuthValidator.validarPasswordLogin(s.passwordActual)
        val eNueva = AuthValidator.validarPasswordNueva(s.passwordNueva)
        val eConf = AuthValidator.validarConfirmacion(s.passwordNueva, s.passwordConfirmacion)
        if (eActual != null || eNueva != null || eConf != null) {
            _estado.update { it.copy(errorPasswordActual = eActual, errorPasswordNueva = eNueva, errorPasswordConfirmacion = eConf) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cambiandoPassword = true) }
            try {
                val msg = auth.cambiarPassword(s.passwordActual, s.passwordNueva)
                _estado.update {
                    it.copy(cambiandoPassword = false, passwordActual = "", passwordNueva = "", passwordConfirmacion = "", mensaje = msg)
                }
            } catch (e: Exception) {
                _estado.update { it.copy(cambiandoPassword = false, mensaje = e.mensajeUsuario) }
            }
        }
    }

    // ---------- Locales ----------

    // Activa o apaga las notificaciones de plazos
    fun cambiarRecordatorios(activo: Boolean) {
        viewModelScope.launch { preferencias.cambiarRecordatorios(activo) }
    }

    // Activa o apaga el texto grande
    fun cambiarTextoGrande(activo: Boolean) {
        viewModelScope.launch { preferencias.cambiarTextoGrande(activo) }
    }

    /** Guarda la nueva foto de perfil y borra el archivo de la anterior. */
    fun guardarFoto(ruta: String?) {
        viewModelScope.launch {
            val anterior = preferencias.perfil.first().foto
            preferencias.guardarFoto(ruta)
            if (anterior != null && anterior != ruta) GestorFotos.eliminar(anterior)
        }
    }

    // Cierra la sesion y vuelve al login
    fun cerrarSesion() {
        viewModelScope.launch { auth.cerrarSesion() }
    }

    // Borra el mensaje despues de mostrarlo
    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    // Muestra un mensaje que viene de la pantalla
    fun avisar(texto: String) = _estado.update { it.copy(mensaje = texto) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TutorApp).contenedor
                PerfilViewModel(c.authRepository, c.preferencias)
            }
        }
    }
}
