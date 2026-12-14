package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.Tarea
import cl.duoc.tutorvirtual.data.repository.ArchivoNuevo
import cl.duoc.tutorvirtual.data.repository.TareaRepository
import cl.duoc.tutorvirtual.validation.TareaErrores
import cl.duoc.tutorvirtual.validation.TareaValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

// =====================================================================================
// LISTA DE TAREAS
// =====================================================================================

data class TareasUiState(
    val cargando: Boolean = true,
    val todas: List<Tarea> = emptyList(),
    val filtro: Asignatura? = null,
    val puedePublicar: Boolean = false
) {
    val visibles: List<Tarea> get() = if (filtro == null) todas else todas.filter { it.asignatura == filtro }
}

/** Lista de tareas guardadas en el celular (Room), filtrada por asignatura. */
class TareasViewModel(
    repositorio: TareaRepository,
    perfil: Flow<Perfil>
) : ViewModel() {

    // null = todavía no elige filtro: se usa la asignatura del estudiante
    private val filtroElegido = MutableStateFlow<FiltroAsignatura?>(null)

    val estado: StateFlow<TareasUiState> =
        combine(repositorio.observarTareas(), perfil, filtroElegido) { tareas, p, elegido ->
            TareasUiState(
                cargando = false,
                todas = tareas,
                filtro = if (elegido == null) p.asignatura else elegido.asignatura,
                puedePublicar = p.rol.puedePublicarTareas
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TareasUiState())

    /** null = "Todas". */
    fun elegirFiltro(asignatura: Asignatura?) {
        filtroElegido.value = FiltroAsignatura(asignatura)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TutorApp).contenedor
                TareasViewModel(c.tareaRepository, c.preferencias.perfil)
            }
        }
    }
}

/** Envoltorio para distinguir "eligió Todas" (asignatura null) de "aún no elige". */
private data class FiltroAsignatura(val asignatura: Asignatura?)

// =====================================================================================
// DETALLE DE TAREA + MATERIAL
// =====================================================================================

/** Pedido a la pantalla de abrir un archivo guardado en el celular. */
data class AbrirArchivo(val archivo: File, val adjunto: Adjunto)

private data class ControlDetalle(
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val abrir: AbrirArchivo? = null,
    val eliminada: Boolean = false
)

data class TareaDetalleUiState(
    val cargando: Boolean = true,
    val tarea: Tarea? = null,
    val puedeEditar: Boolean = false,
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val abrir: AbrirArchivo? = null,
    val eliminada: Boolean = false
)

/**
 * El estudiante solo puede VER el material (en modo solo lectura).
 * El docente autor (o metodólogo/admin) puede agregar o quitar archivos.
 */
class TareaDetalleViewModel(
    private val repositorio: TareaRepository,
    perfil: Flow<Perfil>,
    private val tareaId: Long
) : ViewModel() {

    private val control = MutableStateFlow(ControlDetalle())

    val estado: StateFlow<TareaDetalleUiState> =
        combine(repositorio.observarTarea(tareaId), perfil, control) { tarea, p, c ->
            TareaDetalleUiState(
                cargando = false,
                tarea = tarea,
                // Polimorfismo: cada rol responde distinto a puedeEditarTarea
                puedeEditar = tarea != null && p.rol.puedeEditarTarea(tarea.autorCorreo, p.correo),
                guardando = c.guardando,
                mensaje = c.mensaje,
                abrir = c.abrir,
                eliminada = c.eliminada
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TareaDetalleUiState())

    fun abrir(adjunto: Adjunto) {
        val archivo = File(adjunto.ruta)
        if (!archivo.exists()) {
            control.update { it.copy(mensaje = "El archivo ya no está en el teléfono") }
            return
        }
        control.update { it.copy(abrir = AbrirArchivo(archivo, adjunto)) }
    }

    fun archivoAbierto() = control.update { it.copy(abrir = null) }

    /** Copia el archivo elegido a la carpeta privada de la app y lo registra en Room. */
    fun agregar(archivo: ArchivoNuevo) {
        val error = TareaValidator.validarArchivo(archivo.nombre, archivo.bytes.size.toLong())
        if (error != null) {
            control.update { it.copy(mensaje = error) }
            return
        }
        viewModelScope.launch {
            control.update { it.copy(guardando = true) }
            try {
                repositorio.agregarAdjunto(tareaId, archivo)
                control.update { it.copy(guardando = false, mensaje = "\"${archivo.nombre}\" agregado") }
            } catch (e: Exception) {
                control.update { it.copy(guardando = false, mensaje = "No se pudo guardar el archivo") }
            }
        }
    }

    fun eliminarAdjunto(adjunto: Adjunto) {
        viewModelScope.launch {
            repositorio.eliminarAdjunto(adjunto)
            control.update { it.copy(mensaje = "Archivo eliminado") }
        }
    }

    fun eliminarTarea() {
        viewModelScope.launch {
            repositorio.eliminar(tareaId)
            control.update { it.copy(eliminada = true) }
        }
    }

    fun avisar(texto: String) = control.update { it.copy(mensaje = texto) }
    fun mensajeMostrado() = control.update { it.copy(mensaje = null) }

    companion object {
        fun factory(tareaId: Long) = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TutorApp).contenedor
                TareaDetalleViewModel(c.tareaRepository, c.preferencias.perfil, tareaId)
            }
        }
    }
}

// =====================================================================================
// FORMULARIO DE TAREA (docentes)
// =====================================================================================

data class TareaFormUiState(
    val id: Long = 0,
    val titulo: String = "",
    val descripcion: String = "",
    val asignatura: Asignatura? = null,
    val fechaEntrega: LocalDate? = null,
    val errores: TareaErrores = TareaErrores(),
    val esEdicion: Boolean = false,
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val guardadaId: Long? = null,
    val mensaje: String? = null
)

class TareaFormViewModel(
    private val repositorio: TareaRepository,
    private val perfil: Flow<Perfil>,
    tareaId: Long?
) : ViewModel() {

    private val _estado = MutableStateFlow(TareaFormUiState(esEdicion = tareaId != null))
    val estado: StateFlow<TareaFormUiState> = _estado.asStateFlow()

    private var original: Tarea? = null

    init {
        if (tareaId != null) viewModelScope.launch {
            _estado.update { it.copy(cargando = true) }
            val t = repositorio.observarTarea(tareaId).first()
            original = t
            _estado.update {
                if (t == null) it.copy(cargando = false, mensaje = "No se encontró la tarea")
                else it.copy(
                    id = t.id, titulo = t.titulo, descripcion = t.descripcion,
                    asignatura = t.asignatura, fechaEntrega = t.fechaEntrega, cargando = false
                )
            }
        }
    }

    fun onTituloChange(v: String) = _estado.update {
        it.copy(titulo = v, errores = it.errores.copy(titulo = TareaValidator.validarTitulo(v)))
    }

    fun onDescripcionChange(v: String) = _estado.update {
        it.copy(descripcion = v, errores = it.errores.copy(descripcion = TareaValidator.validarDescripcion(v)))
    }

    fun onAsignaturaChange(v: Asignatura) = _estado.update { it.copy(asignatura = v, errores = it.errores.copy(asignatura = null)) }

    fun onFechaChange(v: LocalDate?) = _estado.update { it.copy(fechaEntrega = v) }

    fun guardar() {
        val s = _estado.value
        if (s.guardando) return
        val errores = TareaValidator.validarTodo(s.titulo, s.descripcion, s.asignatura)
        if (errores.hayErrores) {
            _estado.update { it.copy(errores = errores, mensaje = "Revisa los campos marcados en rojo") }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true) }
            try {
                val p = perfil.first()
                val guardada = repositorio.guardar(
                    Tarea(
                        id = s.id,
                        titulo = s.titulo,
                        descripcion = s.descripcion,
                        asignatura = s.asignatura!!,
                        fechaEntrega = s.fechaEntrega,
                        autorCorreo = original?.autorCorreo ?: p.correo,
                        autorNombre = original?.autorNombre ?: p.nombre,
                        adjuntos = original?.adjuntos.orEmpty()
                    )
                )
                _estado.update { it.copy(guardando = false, guardadaId = guardada.id) }
            } catch (e: Exception) {
                _estado.update { it.copy(guardando = false, mensaje = "No se pudo guardar la tarea") }
            }
        }
    }

    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    companion object {
        fun factory(tareaId: Long?) = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TutorApp).contenedor
                TareaFormViewModel(c.tareaRepository, c.preferencias.perfil, tareaId)
            }
        }
    }
}
