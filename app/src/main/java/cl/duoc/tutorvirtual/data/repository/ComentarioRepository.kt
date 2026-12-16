package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.local.room.ComentarioDao
import cl.duoc.tutorvirtual.data.local.room.aEntidad
import cl.duoc.tutorvirtual.data.local.room.aModelo
import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.Comentario
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.ResumenConversacion
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime

/**
 * Conversacion de los hitos (se guarda en el celular con Room).
 * Los archivos adjuntos se copian a la carpeta PRIVADA [carpeta] (filesDir/comentarios).
 */
class ComentarioRepository(
    private val dao: ComentarioDao,
    private val carpeta: File
) {

    // Comentarios de un hito convertidos al modelo
    fun observarDe(hitoId: Long): Flow<List<Comentario>> =
        dao.observarDe(hitoId).map { lista -> lista.map { it.aModelo() } }

    /** hitoId -> cuantos comentarios tiene y si el ultimo es de un docente. */
    fun observarResumen(): Flow<Map<Long, ResumenConversacion>> =
        dao.observarResumen().map { filas ->
            filas.associate { it.hitoId to ResumenConversacion(it.cantidad, it.ultimoEsDocente) }
        }

    /** Publica un comentario del [autor]. Si trae [archivo], primero lo copia a la carpeta privada. */
    suspend fun agregar(hitoId: Long, autor: Perfil, texto: String, archivo: ArchivoNuevo?): Comentario {
        val adjunto = archivo?.let { guardarArchivo(it) }
        val nuevo = Comentario(
            hitoId = hitoId,
            autorNombre = autor.nombre.ifBlank { autor.correo },
            autorCorreo = autor.correo,
            autorRol = autor.rol.etiqueta,
            esDocente = autor.rol.puedeAprobarHitos,   // profesor guia y administrador
            texto = texto.trim(),
            fecha = LocalDateTime.now(),
            adjunto = adjunto
        )
        val id = dao.insertar(nuevo.aEntidad())
        return nuevo.copy(id = id)
    }

    /** Borra el comentario y su archivo (si tenia). */
    suspend fun eliminar(comentario: Comentario) {
        dao.eliminar(comentario.aEntidad())
        comentario.adjunto?.ruta?.let { ruta -> withContext(Dispatchers.IO) { File(ruta).delete() } }
    }

    // Copia el archivo del comentario a la carpeta privada
    private suspend fun guardarArchivo(archivo: ArchivoNuevo): Adjunto = withContext(Dispatchers.IO) {
        carpeta.mkdirs()
        val nombreSeguro = archivo.nombre.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val destino = File(carpeta, "${System.currentTimeMillis()}_$nombreSeguro")
        destino.writeBytes(archivo.bytes)
        Adjunto(
            id = 0,
            nombreArchivo = archivo.nombre,
            tipoMime = archivo.tipoMime,
            tipo = tipoDe(archivo.nombre, archivo.tipoMime),
            tamanoBytes = archivo.bytes.size.toLong(),
            ruta = destino.absolutePath
        )
    }

    // Decide si el archivo es PDF, Word o imagen
    private fun tipoDe(nombre: String, mime: String): TipoAdjunto {
        val n = nombre.lowercase()
        return when {
            mime == "application/pdf" || n.endsWith(".pdf") -> TipoAdjunto.PDF
            mime.startsWith("image/") -> TipoAdjunto.IMAGEN
            else -> TipoAdjunto.WORD
        }
    }
}
