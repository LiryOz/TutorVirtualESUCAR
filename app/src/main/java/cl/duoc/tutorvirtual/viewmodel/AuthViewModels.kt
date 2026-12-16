package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.remote.mensajeUsuario
import cl.duoc.tutorvirtual.data.repository.AuthRepository
import cl.duoc.tutorvirtual.data.repository.DatosRegistro
import cl.duoc.tutorvirtual.validation.AuthValidator
import cl.duoc.tutorvirtual.validation.PerfilValidator
import cl.duoc.tutorvirtual.validation.ServidorValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Repositorio de autenticacion compartido por toda la app. */
private fun androidx.lifecycle.viewmodel.CreationExtras.auth(): AuthRepository =
    (this[APPLICATION_KEY] as TutorApp).contenedor.authRepository

// =====================================================================================
// LOGIN
// =====================================================================================

// Estado de la pantalla de login: lo escrito, errores y si esta cargando
data class LoginUiState(
    val correo: String = "",
    val password: String = "",
    val errorCorreo: String? = null,
    val errorPassword: String? = null,
    val cargando: Boolean = false,
    val error: String? = null,
    val exito: Boolean = false,
    // ---- Configurar servidor (IP del notebook) ----
    val servidor: String = "",              // direccion guardada
    val editandoServidor: Boolean = false,  // dialogo abierto
    val servidorEscrito: String = "",
    val errorServidor: String? = null,
    val probandoServidor: Boolean = false
)

/** Inicio de sesion: valida en el celular y luego pregunta al backend (token JWT). */
class LoginViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    init {
        // Muestra en pantalla a que direccion se esta conectando la app
        viewModelScope.launch {
            auth.servidor.collect { url -> _estado.update { it.copy(servidor = url) } }
        }
    }

    // Se llama cada vez que cambia el correo escrito
    fun onCorreoChange(v: String) = _estado.update {
        it.copy(correo = v, errorCorreo = if (it.errorCorreo != null) AuthValidator.validarCorreo(v) else null, error = null)
    }

    // Se llama cada vez que cambia la contrasena escrita
    fun onPasswordChange(v: String) = _estado.update {
        it.copy(password = v, errorPassword = null, error = null)
    }

    // Valida los campos y pide la sesion al backend
    fun iniciarSesion() {
        val s = _estado.value
        if (s.cargando) return
        val errCorreo = AuthValidator.validarCorreo(s.correo)
        val errPass = AuthValidator.validarPasswordLogin(s.password)
        if (errCorreo != null || errPass != null) {
            _estado.update { it.copy(errorCorreo = errCorreo, errorPassword = errPass) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                auth.iniciarSesion(s.correo, s.password)
                _estado.update { it.copy(cargando = false, exito = true, password = "") }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeUsuario) }
            }
        }
    }

    // Borra el error despues de mostrarlo
    fun errorMostrado() = _estado.update { it.copy(error = null) }

    // ---------- Configurar servidor ----------

    /** Abre el dialogo mostrando solo la IP (ej: "192.168.1.50"), que es lo que el usuario cambia. */
    fun abrirServidor() = _estado.update {
        val soloIp = it.servidor.removePrefix("http://").removeSuffix("/").removeSuffix(":8080")
        it.copy(editandoServidor = true, servidorEscrito = soloIp, errorServidor = null)
    }

    // Cierra el cuadro para cambiar el servidor
    fun cerrarServidor() = _estado.update { it.copy(editandoServidor = false) }

    // Guarda la direccion del servidor que se esta escribiendo
    fun onServidorChange(v: String) = _estado.update { it.copy(servidorEscrito = v, errorServidor = null) }

    /** Guarda la nueva direccion y prueba si el backend responde en ella. */
    fun guardarServidor() {
        val s = _estado.value
        val error = ServidorValidator.validar(s.servidorEscrito)
        if (error != null) {
            _estado.update { it.copy(errorServidor = error) }
            return
        }
        val url = ServidorValidator.normalizar(s.servidorEscrito)!!
        viewModelScope.launch {
            _estado.update { it.copy(probandoServidor = true) }
            auth.cambiarServidor(url)
            try {
                auth.probarConexion()
                _estado.update {
                    it.copy(probandoServidor = false, editandoServidor = false, error = "Conectado a $url")
                }
            } catch (e: Exception) {
                // Se guarda igual (el backend podria estar apagado), pero se avisa
                _estado.update {
                    it.copy(probandoServidor = false, errorServidor = "Guardado, pero el backend no responde en $url")
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { LoginViewModel(auth()) } }
    }
}

// =====================================================================================
// REGISTRO
// =====================================================================================

// Errores de cada campo del registro (null = campo correcto)
data class RegistroErrores(
    val nombre: String? = null,
    val rut: String? = null,
    val correo: String? = null,
    val password: String? = null,
    val confirmacion: String? = null,
    val asignatura: String? = null,
    val profesorGuia: String? = null
) {
    val hayErrores get() = listOf(nombre, rut, correo, password, confirmacion, asignatura, profesorGuia).any { it != null }
}

// Estado de la pantalla de registro
data class RegistroUiState(
    val nombre: String = "",
    val rut: String = "",
    val correo: String = "",
    val password: String = "",
    val confirmacion: String = "",
    val asignatura: Asignatura? = null,
    val profesorGuia: String = "",
    val errores: RegistroErrores = RegistroErrores(),
    val cargando: Boolean = false,
    val error: String? = null,
    val exito: Boolean = false
) {
    val fortaleza: Int get() = AuthValidator.fortaleza(password)
}

/** Registro de estudiantes (los roles docentes los asigna un administrador). */
class RegistroViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    // Cambia el nombre y lo valida
    fun onNombreChange(v: String) = _estado.update {
        it.copy(nombre = v, errores = it.errores.copy(nombre = PerfilValidator.validarNombre(v)))
    }

    // Cambia el RUT y lo valida
    fun onRutChange(v: String) = _estado.update {
        it.copy(rut = v, errores = it.errores.copy(rut = PerfilValidator.validarRut(v)))
    }

    // Cambia el correo y lo valida
    fun onCorreoChange(v: String) = _estado.update {
        it.copy(correo = v, errores = it.errores.copy(correo = AuthValidator.validarCorreo(v)))
    }

    // Cambia la contrasena y revisa que sea segura
    fun onPasswordChange(v: String) = _estado.update {
        it.copy(
            password = v,
            errores = it.errores.copy(
                password = AuthValidator.validarPasswordNueva(v),
                // Si ya escribio la confirmacion, se revisa de nuevo (dependencia entre campos)
                confirmacion = if (it.confirmacion.isNotEmpty()) AuthValidator.validarConfirmacion(v, it.confirmacion) else null
            )
        )
    }

    // Revisa que la confirmacion sea igual a la contrasena
    fun onConfirmacionChange(v: String) = _estado.update {
        it.copy(confirmacion = v, errores = it.errores.copy(confirmacion = AuthValidator.validarConfirmacion(it.password, v)))
    }

    // Guarda la asignatura elegida
    fun onAsignaturaChange(v: Asignatura) = _estado.update {
        it.copy(asignatura = v, errores = it.errores.copy(asignatura = null))
    }

    // Cambia el nombre del profesor guia
    fun onProfesorGuiaChange(v: String) = _estado.update {
        it.copy(profesorGuia = v, errores = it.errores.copy(profesorGuia = PerfilValidator.validarProfesorGuia(v, Rol.Estudiante)))
    }

    // Valida todo el formulario y crea la cuenta en el backend
    fun registrar() {
        val s = _estado.value
        if (s.cargando) return
        val errores = RegistroErrores(
            nombre = PerfilValidator.validarNombre(s.nombre),
            rut = PerfilValidator.validarRut(s.rut),
            correo = AuthValidator.validarCorreo(s.correo),
            password = AuthValidator.validarPasswordNueva(s.password),
            confirmacion = AuthValidator.validarConfirmacion(s.password, s.confirmacion),
            asignatura = PerfilValidator.validarAsignatura(s.asignatura, Rol.Estudiante),
            profesorGuia = PerfilValidator.validarProfesorGuia(s.profesorGuia, Rol.Estudiante)
        )
        if (errores.hayErrores) {
            _estado.update { it.copy(errores = errores, error = "Revisa los campos marcados en rojo") }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                auth.registrar(DatosRegistro(s.nombre, s.rut, s.correo, s.password, s.asignatura, s.profesorGuia))
                _estado.update { it.copy(cargando = false, exito = true) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeUsuario) }
            }
        }
    }

    // Borra el error despues de mostrarlo
    fun errorMostrado() = _estado.update { it.copy(error = null) }

    companion object {
        val Factory = viewModelFactory { initializer { RegistroViewModel(auth()) } }
    }
}

// =====================================================================================
// RECUPERAR CONTRASEÑA (2 pasos)
// =====================================================================================

// Pasos para recuperar la contrasena: correo -> codigo -> listo
enum class PasoRecuperacion { CORREO, CODIGO, LISTO }

// Estado de la pantalla de recuperar contrasena
data class RecuperarUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.CORREO,
    val correo: String = "",
    val codigo: String = "",
    val password: String = "",
    val confirmacion: String = "",
    val errorCorreo: String? = null,
    val errorCodigo: String? = null,
    val errorPassword: String? = null,
    val errorConfirmacion: String? = null,
    val codigoDemo: String? = null,
    val info: String? = null,
    val cargando: Boolean = false,
    val error: String? = null
)

// ViewModel de la pantalla de recuperar contrasena
class RecuperarViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    // Cambia el correo escrito
    fun onCorreoChange(v: String) = _estado.update { it.copy(correo = v, errorCorreo = null) }
    // Solo deja escribir numeros en el codigo
    fun onCodigoChange(v: String) = _estado.update { it.copy(codigo = v.filter { c -> c.isDigit() }.take(6), errorCodigo = null) }
    // Cambia la nueva contrasena y la valida
    fun onPasswordChange(v: String) = _estado.update { it.copy(password = v, errorPassword = AuthValidator.validarPasswordNueva(v)) }
    // Revisa que la confirmacion sea igual a la nueva contrasena
    fun onConfirmacionChange(v: String) = _estado.update {
        it.copy(confirmacion = v, errorConfirmacion = AuthValidator.validarConfirmacion(it.password, v))
    }

    /** Paso 1: el backend genera un codigo de 6 digitos. */
    fun enviarCodigo() {
        val s = _estado.value
        val err = AuthValidator.validarCorreo(s.correo)
        if (err != null) { _estado.update { it.copy(errorCorreo = err) }; return }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val r = auth.solicitarRecuperacion(s.correo)
                _estado.update {
                    it.copy(cargando = false, paso = PasoRecuperacion.CODIGO, info = r.mensaje, codigoDemo = r.codigoDemo)
                }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeUsuario) }
            }
        }
    }

    /** Paso 2: codigo + nueva contraseña. */
    fun restablecer() {
        val s = _estado.value
        val eCod = AuthValidator.validarCodigo(s.codigo)
        val ePass = AuthValidator.validarPasswordNueva(s.password)
        val eConf = AuthValidator.validarConfirmacion(s.password, s.confirmacion)
        if (eCod != null || ePass != null || eConf != null) {
            _estado.update { it.copy(errorCodigo = eCod, errorPassword = ePass, errorConfirmacion = eConf) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val msg = auth.restablecer(s.correo, s.codigo, s.password)
                _estado.update { it.copy(cargando = false, paso = PasoRecuperacion.LISTO, info = msg) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeUsuario) }
            }
        }
    }

    // Vuelve al primer paso para escribir otro correo
    fun volverAlCorreo() = _estado.update { it.copy(paso = PasoRecuperacion.CORREO, codigo = "", codigoDemo = null) }

    // Borra el error despues de mostrarlo
    fun errorMostrado() = _estado.update { it.copy(error = null) }

    companion object {
        val Factory = viewModelFactory { initializer { RecuperarViewModel(auth()) } }
    }
}
