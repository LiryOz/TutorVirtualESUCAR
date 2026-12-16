package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.local.room.MaterialDao
import cl.duoc.tutorvirtual.data.local.room.MaterialEntity
import cl.duoc.tutorvirtual.data.local.room.aModelo
import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

/** Archivo que se eligio (desde los archivos del telefono o la camara), listo para guardar. */
class ArchivoNuevo(val nombre: String, val tipoMime: String, val bytes: ByteArray)

/**
 * Material que el profesor deja en cada hito (PDF, Word o imagen), guardado SOLO en el celular:
 *  - Los datos de cada archivo van a Room (tabla material_hitos).
 *  - El archivo se copia a la carpeta PRIVADA de la app (otras apps no lo pueden cambiar).
 * Es una interfaz para poder usar una version falsa en las pruebas.
 */
interface MaterialRepository {
    // Archivos de un hito
    fun observarDe(hitoId: Long): Flow<List<Adjunto>>
    /** hitoId -> cuantos archivos tiene (para la lista de hitos). */
    fun observarConteo(): Flow<Map<Long, Int>>
    // Guarda un archivo nuevo en el hito
    suspend fun agregar(hitoId: Long, archivo: ArchivoNuevo, autorNombre: String): Adjunto
    // Quita un archivo del hito
    suspend fun eliminar(material: Adjunto)
    /** Deja los PDF de ejemplo en hitos que ya existen. Devuelve true si ya quedo listo. */
    suspend fun cargarMaterialInicial(hitos: List<Hito>): Boolean
}

// Version real: Room + carpeta privada del celular
class MaterialRepositoryLocal(
    private val dao: MaterialDao,
    private val carpeta: File,                          // filesDir/material
    private val abrirAsset: (String) -> InputStream     // lee archivos de app/src/main/assets
) : MaterialRepository {

    // Lee la tabla y la convierte al modelo
    override fun observarDe(hitoId: Long): Flow<List<Adjunto>> =
        dao.observarDe(hitoId).map { lista -> lista.map { it.aModelo() } }

    // Agrupa por hito y cuenta los archivos
    override fun observarConteo(): Flow<Map<Long, Int>> =
        dao.observarTodo().map { lista -> lista.groupingBy { it.hitoId }.eachCount() }

    // Copia el archivo y guarda la fila
    override suspend fun agregar(hitoId: Long, archivo: ArchivoNuevo, autorNombre: String): Adjunto {
        // 1) se copia el archivo a la carpeta privada (en segundo plano)
        val destino = withContext(Dispatchers.IO) {
            carpeta.mkdirs()
            // se antepone la hora para que dos archivos con el mismo nombre no se pisen
            val f = File(carpeta, "${System.currentTimeMillis()}_${nombreSeguro(archivo.nombre)}")
            f.writeBytes(archivo.bytes)
            f
        }
        // 2) se guarda la fila en Room
        val fila = MaterialEntity(
            hitoId = hitoId,
            nombreArchivo = archivo.nombre,
            tipoMime = archivo.tipoMime,
            tipo = tipoDe(archivo.nombre, archivo.tipoMime).name,
            tamanoBytes = archivo.bytes.size.toLong(),
            ruta = destino.absolutePath,
            autorNombre = autorNombre
        )
        val id = dao.insertar(fila)
        return fila.copy(id = id).aModelo()
    }

    /** Borra la fila y tambien el archivo del celular. */
    override suspend fun eliminar(material: Adjunto) {
        withContext(Dispatchers.IO) { File(material.ruta).delete() }
        dao.eliminar(material.id)
    }

    // PDF de ejemplo en los hitos (solo la primera vez)
    override suspend fun cargarMaterialInicial(hitos: List<Hito>): Boolean {
        if (dao.contar() > 0) return true           // ya hay material: no se repite
        if (hitos.isEmpty()) return false           // sin hitos se intenta la proxima vez

        // Se limpian archivos viejos de la carpeta (de versiones anteriores de la app)
        withContext(Dispatchers.IO) { carpeta.listFiles()?.forEach { it.delete() } }

        // Programa de Titulo I -> primer avance; Programa de Titulo II -> informe final
        val primero = hitos.find { it.titulo.startsWith("Avance 1", ignoreCase = true) } ?: hitos.first()
        val ultimo = hitos.find { it.titulo.contains("Informe final", ignoreCase = true) } ?: hitos.last()
        agregarDesdeAssets(primero.id, "material/programa_trabajo_titulo_1.pdf", "Programa Trabajo de Título I.pdf")
        agregarDesdeAssets(ultimo.id, "material/programa_trabajo_titulo_2.pdf", "Programa Trabajo de Título II.pdf")
        return true
    }

    // Lee un PDF incluido en la app (assets) y lo deja como material del hito
    private suspend fun agregarDesdeAssets(hitoId: Long, asset: String, nombre: String) {
        val bytes = withContext(Dispatchers.IO) { abrirAsset(asset).use { it.readBytes() } }
        agregar(hitoId, ArchivoNuevo(nombre, "application/pdf", bytes), "Carlos Profesor")
    }

    // Cambia espacios y simbolos por "_" para que el nombre sirva como archivo
    private fun nombreSeguro(nombre: String) = nombre.replace(Regex("[^A-Za-z0-9._-]"), "_")

    companion object {
        /** Decide si el archivo es PDF, Word o imagen (por su extension o su tipo). */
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
