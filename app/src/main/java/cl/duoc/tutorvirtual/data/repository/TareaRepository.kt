package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.local.room.AdjuntoEntity
import cl.duoc.tutorvirtual.data.local.room.TareaDao
import cl.duoc.tutorvirtual.data.local.room.aEntidad
import cl.duoc.tutorvirtual.data.local.room.aModelo
import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Tarea
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.time.LocalDate

/** Archivo que el docente eligió (desde sus archivos o la cámara), listo para guardar. */
class ArchivoNuevo(val nombre: String, val tipoMime: String, val bytes: ByteArray)

/**
 * Tareas y material, guardados SOLO en el celular:
 *  - Los datos de la tarea y de cada archivo van a Room (SQLite).
 *  - El archivo (PDF, Word, foto) se copia a la carpeta PRIVADA de la app:
 *    otras apps no pueden modificarlo y se puede abrir sin internet.
 * Es una interfaz para poder usar una versión falsa en las pruebas unitarias.
 */
interface TareaRepository {
    fun observarTareas(): Flow<List<Tarea>>
    fun observarTarea(id: Long): Flow<Tarea?>
    /** id = 0 → crea; si no, actualiza. */
    suspend fun guardar(tarea: Tarea): Tarea
    suspend fun eliminar(id: Long)
    suspend fun agregarAdjunto(tareaId: Long, archivo: ArchivoNuevo): Adjunto
    suspend fun eliminarAdjunto(adjunto: Adjunto)
    /** Crea "Trabajo de Título I" y "II" con el PDF de su programa (se llama una sola vez). */
    suspend fun cargarTareasIniciales()
}

class TareaRepositoryLocal(
    private val dao: TareaDao,
    private val carpeta: File,                          // filesDir/material
    private val abrirAsset: (String) -> InputStream     // lee archivos de app/src/main/assets
) : TareaRepository {

    /** Junta cada tarea con sus adjuntos. Se actualiza sola cuando cambia cualquiera de las dos tablas. */
    override fun observarTareas(): Flow<List<Tarea>> =
        combine(dao.observarTareas(), dao.observarAdjuntos()) { tareas, adjuntos ->
            tareas.map { t -> t.aModelo(adjuntos.filter { it.tareaId == t.id }.map { it.aModelo() }) }
        }

    override fun observarTarea(id: Long): Flow<Tarea?> =
        observarTareas().map { lista -> lista.firstOrNull { it.id == id } }

    override suspend fun guardar(tarea: Tarea): Tarea =
        if (tarea.id == 0L) {
            val id = dao.insertarTarea(tarea.aEntidad())
            tarea.copy(id = id)
        } else {
            dao.actualizarTarea(tarea.aEntidad())
            tarea
        }

    /** Borra la tarea, sus filas de adjuntos y los archivos del celular. */
    override suspend fun eliminar(id: Long) {
        dao.adjuntosDe(id).forEach { borrarArchivo(it.ruta) }
        dao.eliminarAdjuntosDe(id)
        dao.eliminarTarea(id)
    }

    override suspend fun agregarAdjunto(tareaId: Long, archivo: ArchivoNuevo): Adjunto {
        val destino = withContext(Dispatchers.IO) {
            carpeta.mkdirs()
            // Se antepone la hora para que dos archivos con el mismo nombre no se pisen
            val f = File(carpeta, "${System.currentTimeMillis()}_${nombreSeguro(archivo.nombre)}")
            f.writeBytes(archivo.bytes)
            f
        }
        val entidad = AdjuntoEntity(
            tareaId = tareaId,
            nombreArchivo = archivo.nombre,
            tipoMime = archivo.tipoMime,
            tipo = tipoDe(archivo.nombre, archivo.tipoMime).name,
            tamanoBytes = archivo.bytes.size.toLong(),
            ruta = destino.absolutePath
        )
        val id = dao.insertarAdjunto(entidad)
        return entidad.copy(id = id).aModelo()
    }

    override suspend fun eliminarAdjunto(adjunto: Adjunto) {
        borrarArchivo(adjunto.ruta)
        dao.eliminarAdjunto(adjunto.id)
    }

    override suspend fun cargarTareasIniciales() {
        if (dao.contarTareas() > 0) return
        crearTareaInicial(
            titulo = "Trabajo de Título I",
            descripcion = "Revisa el programa oficial de la asignatura (PDF adjunto): resultados de aprendizaje, " +
                "unidades (Estudio de casos, Fases del estudio de caso I y II) y evaluación " +
                "(Parcial 1: 30%, Parcial 2: 30%, Final: 40%). Para el primer Estado de Avance prepara el " +
                "planteamiento del problema: objetivos, delimitación, preguntas de investigación, " +
                "justificación y análisis de viabilidad.",
            asignatura = Asignatura.TT1,
            fecha = LocalDate.of(2026, 4, 24),
            asset = "material/programa_trabajo_titulo_1.pdf",
            nombrePdf = "Programa Trabajo de Título I.pdf"
        )
        crearTareaInicial(
            titulo = "Trabajo de Título II",
            descripcion = "Programa oficial de Trabajo de Título II (PDF adjunto). Revisa los requisitos del " +
                "informe final y prepara la defensa solemne según el calendario académico.",
            asignatura = Asignatura.TT2,
            fecha = LocalDate.of(2026, 11, 6),
            asset = "material/programa_trabajo_titulo_2.pdf",
            nombrePdf = "Programa Trabajo de Título II.pdf"
        )
    }

    private suspend fun crearTareaInicial(
        titulo: String, descripcion: String, asignatura: Asignatura,
        fecha: LocalDate, asset: String, nombrePdf: String
    ) {
        val tarea = guardar(
            Tarea(0, titulo, descripcion, asignatura, fecha, "profesor@esucar.cl", "Carlos Profesor")
        )
        val bytes = withContext(Dispatchers.IO) { abrirAsset(asset).use { it.readBytes() } }
        agregarAdjunto(tarea.id, ArchivoNuevo(nombrePdf, "application/pdf", bytes))
    }

    private suspend fun borrarArchivo(ruta: String) = withContext(Dispatchers.IO) { File(ruta).delete() }

    private fun nombreSeguro(nombre: String) = nombre.replace(Regex("[^A-Za-z0-9._-]"), "_")

    companion object {
        /** Decide si el archivo es PDF, Word o imagen (por su extensión o su tipo). */
        fun tipoDe(nombre: String, mime: String): TipoAdjunto {
            val n = nombre.lowercase()
            return when {
                n.endsWith(".pdf") || mime == "application/pdf" -> TipoAdjunto.PDF
                n.endsWith(".doc") || n.endsWith(".docx") || mime.contains("word") -> TipoAdjunto.WORD
                else -> TipoAdjunto.IMAGEN
            }
        }
    }
}
