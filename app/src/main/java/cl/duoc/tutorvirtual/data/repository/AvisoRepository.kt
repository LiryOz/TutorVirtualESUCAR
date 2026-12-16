package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.model.Aviso
import cl.duoc.tutorvirtual.data.remote.AvisoRequest
import cl.duoc.tutorvirtual.data.remote.TutorApi
import cl.duoc.tutorvirtual.data.remote.llamarApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Avisos masivos (vienen del backend para que lleguen a todos los celulares).
 * Es una interfaz para poder usar una version falsa en las pruebas.
 */
interface AvisoRepository {
    // Lista de avisos (se actualiza sola)
    fun observarAvisos(): Flow<List<Aviso>>
    /** Descarga los avisos del backend. */
    suspend fun sincronizar()
    // Publica un aviso nuevo
    suspend fun publicar(titulo: String, mensaje: String): Aviso
    // Borra un aviso
    suspend fun eliminar(id: Long)
}

// Version real: llama al backend
class AvisoRepositoryRemoto(private val api: TutorApi) : AvisoRepository {

    // Copia en memoria de la ultima lista descargada
    private val avisos = MutableStateFlow<List<Aviso>>(emptyList())

    // Se entrega la copia en memoria
    override fun observarAvisos(): Flow<List<Aviso>> = avisos.asStateFlow()

    // GET /avisos y se reemplaza la lista
    override suspend fun sincronizar() {
        avisos.value = llamarApi { api.listarAvisos() }.map { it.aModelo() }
    }

    // POST /avisos y se agrega arriba de la lista
    override suspend fun publicar(titulo: String, mensaje: String): Aviso {
        val nuevo = llamarApi { api.publicarAviso(AvisoRequest(titulo.trim(), mensaje.trim())) }.aModelo()
        avisos.update { listOf(nuevo) + it }          // el nuevo queda primero
        return nuevo
    }

    // DELETE /avisos/{id} y se saca de la lista
    override suspend fun eliminar(id: Long) {
        llamarApi { api.eliminarAviso(id) }
        avisos.update { lista -> lista.filter { it.id != id } }
    }
}
