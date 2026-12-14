package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.local.room.EventoDao
import cl.duoc.tutorvirtual.data.local.room.aEntidad
import cl.duoc.tutorvirtual.data.local.room.aModelo
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.data.model.Feriado
import cl.duoc.tutorvirtual.data.remote.EventoRequest
import cl.duoc.tutorvirtual.data.remote.FeriadosApi
import cl.duoc.tutorvirtual.data.remote.TutorApi
import cl.duoc.tutorvirtual.data.remote.llamarApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Calendario académico.
 *  - LECTURA: siempre desde Room (funciona sin internet).
 *  - sincronizar(): descarga del backend y actualiza Room.
 *  - ESCRITURA (docentes): primero el backend; si responde OK, se actualiza Room.
 *  - Feriados: API externa pública, separada de nuestros datos.
 */
interface CalendarioRepository {
    fun observarEventos(): Flow<List<EventoCalendario>>
    suspend fun obtener(id: Long): EventoCalendario?
    suspend fun sincronizar()
    /** id = 0 → crea; si no, actualiza. */
    suspend fun guardar(evento: EventoCalendario): EventoCalendario
    suspend fun eliminar(id: Long)
    suspend fun feriados(anio: Int): List<Feriado>
}

class CalendarioRepositoryRemoto(
    private val api: TutorApi,
    private val feriadosApi: FeriadosApi,
    private val dao: EventoDao
) : CalendarioRepository {

    // Los feriados de un año no cambian: se guardan en memoria para no repetir la llamada
    private val cacheFeriados = mutableMapOf<Int, List<Feriado>>()

    override fun observarEventos(): Flow<List<EventoCalendario>> =
        dao.observarTodos().map { lista -> lista.map { it.aModelo() } }

    override suspend fun obtener(id: Long): EventoCalendario? = dao.obtener(id)?.aModelo()

    override suspend fun sincronizar() {
        val remotos = llamarApi { api.listarEventos() }
        dao.reemplazarTodo(remotos.map { it.aModelo().aEntidad() })
    }

    override suspend fun guardar(evento: EventoCalendario): EventoCalendario {
        val cuerpo = EventoRequest(
            titulo = evento.titulo.trim(),
            descripcion = evento.descripcion?.trim()?.ifBlank { null },
            fechaInicio = evento.fechaInicio.toString(),
            fechaFin = evento.fechaFin.toString(),
            categoria = evento.categoria.name
        )
        val guardado = llamarApi {
            if (evento.id == 0L) api.crearEvento(cuerpo) else api.actualizarEvento(evento.id, cuerpo)
        }.aModelo()
        dao.guardar(guardado.aEntidad())
        return guardado
    }

    override suspend fun eliminar(id: Long) {
        llamarApi { api.eliminarEvento(id) }
        dao.eliminar(id)
    }

    override suspend fun feriados(anio: Int): List<Feriado> =
        cacheFeriados[anio] ?: llamarApi { feriadosApi.feriadosDeChile(anio) }
            .map { it.aModelo() }
            .also { cacheFeriados[anio] = it }
}
