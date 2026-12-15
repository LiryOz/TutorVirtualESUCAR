package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tutorvirtual.TutorApp
import cl.duoc.tutorvirtual.data.model.Comentario
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.repository.ArchivoNuevo
import cl.duoc.tutorvirtual.data.repository.ComentarioRepository
import cl.duoc.tutorvirtual.data.repository.HitoRepository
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

/** Lo que el usuario está escribiendo y los avisos de la pantalla. */
data class BorradorComentario(
    val texto: String = "",
    val archivo: ArchivoNuevo? = null,
    val error: String? = null,
    val enviando: Boolean = false,
    val mensaje: String? = null
)

data class HitoDetalleUiState(
    val cargando: Boolean = true,
    val hito: Hito? = null,
    val comentarios: List<Comentario> = emptyList(),
    val miCorreo: String = "",
    val puedeComentar: Boolean = false,       // la Visita solo lee
    val puedeEditarHito: Boolean = false,
    val puedeBorrarDeOtros: Boolean = false,  // el administrador modera la conversación
    val hoy: LocalDate = LocalDate.now(),
    val borrador: BorradorComentario = BorradorComentario()
) {
    fun puedeBorrar(c: Comentario) = puedeComentar && (c.esMio(miCorreo) || puedeBorrarDeOtros)
}

/**
 * Detalle de un hito con su conversación: el estudiante comenta avances o dudas
 * (con archivo opcional) y el profesor guía responde.
 */
class HitoDetalleViewModel(
    private val hitoId: Long,
    hitos: HitoRepository,
    private val comentarios: ComentarioRepository,
    private val perfil: Flow<Perfil>
) : ViewModel() {

    private val borrador = MutableStateFlow(BorradorComentario())

    val estado: StateFlow<HitoDetalleUiState> = combine(
        hitos.observarHitos().map { lista -> lista.find { it.id == hitoId } },
        comentarios.observarDe(hitoId),
        perfil,
        borrador
    ) { hito, lista, p, b ->
        HitoDetalleUiState(
            cargando = false,
            hito = hito,
            comentarios = lista,
            miCorreo = p.correo,
            puedeComentar = p.rol.puedeModificarDatos,
            puedeEditarHito = p.rol.puedeModificarDatos,
            puedeBorrarDeOtros = p.rol.puedeAdministrarUsuarios,
            borrador = b
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HitoDetalleUiState())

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

    fun quitarArchivo() = borrador.update { it.copy(archivo = null) }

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

    fun eliminar(comentario: Comentario) {
        if (!estado.value.puedeBorrar(comentario)) return
        viewModelScope.launch {
            comentarios.eliminar(comentario)
            borrador.update { it.copy(mensaje = "Comentario eliminado") }
        }
    }

    fun mensajeMostrado() = borrador.update { it.copy(mensaje = null) }

    companion object {
        fun factory(hitoId: Long) = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TutorApp).contenedor
                HitoDetalleViewModel(hitoId, c.hitoRepository, c.comentarioRepository, c.preferencias.perfil)
            }
        }
    }
}
