package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.Comentario
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.repository.ArchivoNuevo
import cl.duoc.tutorvirtual.data.repository.ComentarioRepository
import cl.duoc.tutorvirtual.data.repository.HitoRepository
import cl.duoc.tutorvirtual.data.repository.MaterialRepository
import cl.duoc.tutorvirtual.validation.ArchivoValidator
import cl.duoc.tutorvirtual.validation.ComentarioValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Lo que el usuario esta escribiendo y los avisos de la pantalla. */
data class BorradorComentario(
    val texto: String = "",
    val archivo: ArchivoNuevo? = null,
    val error: String? = null,
    val enviando: Boolean = false,
    val mensaje: String? = null
)

// Estado de la pantalla de detalle del hito
data class HitoDetalleUiState(
    val cargando: Boolean = true,
    val hito: Hito? = null,
    val comentarios: List<Comentario> = emptyList(),
    val material: List<Adjunto> = emptyList(),   // archivos que dejo el profesor
    val puedeSubirMaterial: Boolean = false,     // profesor guia y administrador
    val subiendoMaterial: Boolean = false,
    val miCorreo: String = "",
    val puedeComentar: Boolean = false,       // la Visita solo lee
    val puedeEditarHito: Boolean = false,
    val puedeBorrarDeOtros: Boolean = false,  // el administrador modera la conversacion
    val hoy: LocalDate = LocalDate.now(),
    val borrador: BorradorComentario = BorradorComentario()
) {
    // Cada uno borra lo suyo; el admin puede borrar todo
    fun puedeBorrar(c: Comentario) = puedeComentar && (c.esMio(miCorreo) || puedeBorrarDeOtros)
}

// Datos que vienen de Room: el hito, su conversacion y su material
private data class DatosHito(val hito: Hito?, val comentarios: List<Comentario>, val material: List<Adjunto>)

/**
 * Detalle de un hito:
 *  - Material del profesor (PDF, Word o imagen): el profesor lo sube y el estudiante lo abre.
 *  - Conversacion: el estudiante comenta avances o dudas y el profesor guia responde.
 */
class HitoDetalleViewModel(
    private val hitoId: Long,
    hitos: HitoRepository,
    private val comentarios: ComentarioRepository,
    private val perfil: Flow<Perfil>,
    private val material: MaterialRepository
) : ViewModel() {

    private val borrador = MutableStateFlow(BorradorComentario())
    private val subiendo = MutableStateFlow(false)   // true mientras se copia un archivo

    // Primero se juntan los datos de Room y despues el perfil y lo que escribe el usuario
    private val datos = combine(
        hitos.observarHitos().map { lista -> lista.find { it.id == hitoId } },
        comentarios.observarDe(hitoId),
        material.observarDe(hitoId)
    ) { hito, lista, archivos -> DatosHito(hito, lista, archivos) }

    val estado: StateFlow<HitoDetalleUiState> = combine(datos, perfil, borrador, subiendo) { d, p, b, sub ->
        HitoDetalleUiState(
            cargando = false,
            hito = d.hito,
            comentarios = d.comentarios,
            material = d.material,
            puedeSubirMaterial = p.rol.puedeSubirMaterial,
            subiendoMaterial = sub,
            miCorreo = p.correo,
            puedeComentar = p.rol.puedeModificarDatos,
            puedeEditarHito = p.rol.puedeModificarDatos,
            puedeBorrarDeOtros = p.rol.puedeAdministrarUsuarios,
            borrador = b
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HitoDetalleUiState())

    // Guarda lo que se esta escribiendo en el comentario
    fun onTextoChange(texto: String) =
        borrador.update { it.copy(texto = texto, error = null) }

    /** Archivo elegido (o null si no se pudo leer). Se valida antes de dejarlo listo para enviar. */
    fun adjuntar(archivo: ArchivoNuevo?) {
        if (archivo == null) {
            borrador.update { it.copy(mensaje = "No se pudo leer el archivo") }
            return
        }
        val error = ComentarioValidator.validarArchivo(archivo.nombre, archivo.bytes.size.toLong())
        borrador.update { if (error != null) it.copy(mensaje = error) else it.copy(archivo = archivo, error = null) }
    }

    // Quita el archivo elegido antes de enviar
    fun quitarArchivo() = borrador.update { it.copy(archivo = null) }

    // Valida y publica el comentario
    fun enviar() {
        val b = borrador.value
        if (b.enviando) return
        val error = ComentarioValidator.validar(b.texto, b.archivo != null)
        if (error != null) {
            borrador.update { it.copy(error = error) }
            return
        }
        borrador.update { it.copy(enviando = true) }
        viewModelScope.launch {
            try {
                comentarios.agregar(hitoId, perfil.first(), b.texto, b.archivo)
                borrador.value = BorradorComentario()   // limpia el cuadro de texto
            } catch (e: Exception) {
                borrador.update { it.copy(enviando = false, mensaje = "No se pudo publicar el comentario") }
            }
        }
    }

    // Borra un comentario (si tiene permiso)
    fun eliminar(comentario: Comentario) {
        if (!estado.value.puedeBorrar(comentario)) return
        viewModelScope.launch {
            comentarios.eliminar(comentario)
            borrador.update { it.copy(mensaje = "Comentario eliminado") }
        }
    }

    // ---------- Material del profesor ----------

    /** El profesor elige un archivo: se valida y se copia a la carpeta privada de la app. */
    fun agregarMaterial(archivo: ArchivoNuevo?) {
        if (!estado.value.puedeSubirMaterial) return
        if (archivo == null) {
            borrador.update { it.copy(mensaje = "No se pudo leer el archivo") }
            return
        }
        val error = ArchivoValidator.validarArchivo(archivo.nombre, archivo.bytes.size.toLong())
        if (error != null) {
            borrador.update { it.copy(mensaje = error) }
            return
        }
        subiendo.value = true
        viewModelScope.launch {
            try {
                val autor = perfil.first()
                material.agregar(hitoId, archivo, autor.nombre.ifBlank { autor.correo })
                borrador.update { it.copy(mensaje = "\"${archivo.nombre}\" agregado al hito") }
            } catch (e: Exception) {
                borrador.update { it.copy(mensaje = "No se pudo guardar el archivo") }
            } finally {
                subiendo.value = false
            }
        }
    }

    // Quita un archivo del material (solo docentes)
    fun eliminarMaterial(archivo: Adjunto) {
        if (!estado.value.puedeSubirMaterial) return
        viewModelScope.launch {
            material.eliminar(archivo)
            borrador.update { it.copy(mensaje = "Archivo quitado del hito") }
        }
    }

    /** Para avisos que vienen de la pantalla (ej: falta una app para abrir Word). */
    fun avisar(texto: String) = borrador.update { it.copy(mensaje = texto) }

    // Borra el mensaje despues de mostrarlo
    fun mensajeMostrado() = borrador.update { it.copy(mensaje = null) }

    companion object {
        // Crea el ViewModel para el hito indicado
        fun factory(hitoId: Long) = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TutorApp).contenedor
                HitoDetalleViewModel(hitoId, c.hitoRepository, c.comentarioRepository, c.preferencias.perfil, c.materialRepository)
            }
        }
    }
}
