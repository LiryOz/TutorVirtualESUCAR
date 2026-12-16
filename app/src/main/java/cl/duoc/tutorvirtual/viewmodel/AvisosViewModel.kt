package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.Aviso
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.remote.mensajeUsuario
import cl.duoc.tutorvirtual.data.repository.AvisoRepository
import cl.duoc.tutorvirtual.validation.AvisoErrores
import cl.duoc.tutorvirtual.validation.AvisoValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que el docente esta escribiendo en el dialogo "Nuevo aviso". */
data class FormularioAviso(
    val abierto: Boolean = false,
    val titulo: String = "",
    val mensaje: String = "",
    val errores: AvisoErrores = AvisoErrores(),
    val enviando: Boolean = false
)

// Parte del estado que maneja la propia pantalla
private data class ControlAvisos(
    val cargando: Boolean = true,
    val sinConexion: Boolean = false,
    val formulario: FormularioAviso = FormularioAviso(),
    val mensaje: String? = null
)

// Estado que ve la pantalla de inicio
data class AvisosUiState(
    val avisos: List<Aviso> = emptyList(),
    val cargando: Boolean = true,
    val sinConexion: Boolean = false,
    val rol: Rol = Rol.Estudiante,
    val miCorreo: String = "",
    val formulario: FormularioAviso = FormularioAviso(),
    val mensaje: String? = null
) {
    // Solo profesor guia y administrador ven el boton "Nuevo aviso"
    val puedePublicar: Boolean get() = rol.puedePublicarAvisos

    // El profesor borra los suyos y el administrador cualquiera
    fun puedeBorrar(aviso: Aviso) = rol.puedeBorrarAviso(aviso.autorCorreo, miCorreo)
}

/**
 * Avisos masivos de la pantalla de inicio.
 *  - Estudiante: los lee.
 *  - Profesor guia y administrador: publican y borran avisos.
 */
class AvisosViewModel(
    private val repositorio: AvisoRepository,
    perfil: Flow<Perfil>
) : ViewModel() {

    private val control = MutableStateFlow(ControlAvisos())

    // Junta la lista del backend, el perfil (permisos) y el estado de la pantalla
    val estado: StateFlow<AvisosUiState> =
        combine(repositorio.observarAvisos(), perfil, control) { lista, p, c ->
            AvisosUiState(
                avisos = lista,
                cargando = c.cargando,
                sinConexion = c.sinConexion,
                rol = p.rol,
                miCorreo = p.correo,
                formulario = c.formulario,
                mensaje = c.mensaje
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AvisosUiState())

    init {
        recargar()
    }

    /** Pide los avisos al backend. Si no hay internet se avisa en la tarjeta. */
    fun recargar() {
        viewModelScope.launch {
            control.update { it.copy(cargando = true) }
            try {
                repositorio.sincronizar()
                control.update { it.copy(cargando = false, sinConexion = false) }
            } catch (e: Exception) {
                control.update { it.copy(cargando = false, sinConexion = true) }
            }
        }
    }

    // ---------- Formulario (solo docentes) ----------

    // Abre el dialogo Nuevo aviso (solo docentes)
    fun abrirFormulario() {
        if (!estado.value.puedePublicar) return
        control.update { it.copy(formulario = FormularioAviso(abierto = true)) }
    }

    // Cierra el dialogo y borra lo escrito
    fun cerrarFormulario() = control.update { it.copy(formulario = FormularioAviso()) }

    // Cambia el titulo y lo valida
    fun onTituloChange(v: String) = control.update {
        val f = it.formulario
        it.copy(formulario = f.copy(titulo = v, errores = f.errores.copy(titulo = AvisoValidator.validarTitulo(v))))
    }

    // Cambia el mensaje y lo valida
    fun onMensajeChange(v: String) = control.update {
        val f = it.formulario
        it.copy(formulario = f.copy(mensaje = v, errores = f.errores.copy(mensaje = AvisoValidator.validarMensaje(v))))
    }

    // Valida y envia el aviso al backend
    fun publicar() {
        val f = control.value.formulario
        if (f.enviando || !estado.value.puedePublicar) return
        // 1) se validan los campos antes de llamar al backend
        val errores = AvisoValidator.validarTodo(f.titulo, f.mensaje)
        if (errores.hayErrores) {
            control.update { it.copy(formulario = f.copy(errores = errores)) }
            return
        }
        // 2) se envia; si sale bien se cierra el dialogo
        control.update { it.copy(formulario = f.copy(enviando = true)) }
        viewModelScope.launch {
            try {
                repositorio.publicar(f.titulo, f.mensaje)
                control.update { it.copy(formulario = FormularioAviso(), mensaje = "Aviso publicado para los estudiantes") }
            } catch (e: Exception) {
                control.update { it.copy(formulario = it.formulario.copy(enviando = false), mensaje = e.mensajeUsuario) }
            }
        }
    }

    // Borra un aviso (si tiene permiso)
    fun eliminar(aviso: Aviso) {
        if (!estado.value.puedeBorrar(aviso)) return
        viewModelScope.launch {
            try {
                repositorio.eliminar(aviso.id)
                control.update { it.copy(mensaje = "Aviso eliminado") }
            } catch (e: Exception) {
                control.update { it.copy(mensaje = e.mensajeUsuario) }
            }
        }
    }

    // Borra el mensaje despues de mostrarlo
    fun mensajeMostrado() = control.update { it.copy(mensaje = null) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TutorApp).contenedor
                AvisosViewModel(c.avisoRepository, c.preferencias.perfil)
            }
        }
    }
}
