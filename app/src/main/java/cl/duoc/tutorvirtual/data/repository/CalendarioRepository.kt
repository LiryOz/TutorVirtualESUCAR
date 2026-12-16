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
 * Calendario academico.
 *  - LECTURA: siempre desde Room (funciona sin internet).
 *  - sincronizar(): descarga del backend y actualiza Room.
 *  - ESCRITURA (docentes): primero el backend; si responde OK, se actualiza Room.
 *  - Feriados: API externa publica, separada de nuestros datos.
 */
interface CalendarioRepository {
    // Lista de actividades guardadas en Room (se actualiza sola)
    fun observarEventos(): Flow<List<EventoCalendario>>
    // Busca una actividad por su id
    suspend fun obtener(id: Long): EventoCalendario?
    // Descarga el calendario del backend
    suspend fun sincronizar()
    /** id = 0 → crea; si no, actualiza. */
    suspend fun guardar(evento: EventoCalendario): EventoCalendario
    // Borra una actividad
    suspend fun eliminar(id: Long)
    // Feriados del anio (API externa)
    suspend fun feriados(anio: Int): List<Feriado>
}

// Version real: backend + Room + API de feriados
class CalendarioRepositoryRemoto(
    private val api: TutorApi,
    private val feriadosApi: FeriadosApi,
    private val dao: EventoDao
) : CalendarioRepository {

    // Los feriados de un año no cambian: se guardan en memoria para no repetir la llamada
    private val cacheFeriados = mutableMapOf<Int, List<Feriado>>()

    // Se lee siempre desde Room
    override fun observarEventos(): Flow<List<EventoCalendario>> =
        dao.observarTodos().map { lista -> lista.map { it.aModelo() } }

    // Busca en Room
    override suspend fun obtener(id: Long): EventoCalendario? = dao.obtener(id)?.aModelo()

    // Reemplaza la copia de Room por lo que tiene el backend
    override suspend fun sincronizar() {
        val remotos = llamarApi { api.listarEventos() }
        dao.reemplazarTodo(remotos.map { it.aModelo().aEntidad() })
    }

    // Primero el backend; si responde OK se guarda en Room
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

    // Primero se borra en el backend y despues en Room
    override suspend fun eliminar(id: Long) {
        llamarApi { api.eliminarEvento(id) }
        dao.eliminar(id)
    }

    // Usa la memoria si el anio ya se pidio antes
    override suspend fun feriados(anio: Int): List<Feriado> =
        cacheFeriados[anio] ?: llamarApi { feriadosApi.feriadosDeChile(anio) }
            .map { it.aModelo() }
            .also { cacheFeriados[anio] = it }
}
