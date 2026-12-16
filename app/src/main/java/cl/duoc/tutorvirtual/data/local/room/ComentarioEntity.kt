package cl.duoc.tutorvirtual.data.local.room

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.Comentario
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Tabla "comentarios" (2.5.1 Room): la conversacion de cada hito.
 * El archivo adjunto (si hay) se guarda en la carpeta privada filesDir/comentarios
 * y aqui solo queda su nombre, tipo, tamaño y ruta.
 */
@Entity(tableName = "comentarios")
data class ComentarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hitoId: Long,
    val autorNombre: String,
    val autorCorreo: String,
    val autorRol: String,
    val esDocente: Boolean,
    val texto: String,
    val fechaEpochMillis: Long,
    val adjuntoNombre: String? = null,
    val adjuntoMime: String? = null,
    val adjuntoTipo: String? = null,
    val adjuntoBytes: Long? = null,
    val adjuntoRuta: String? = null
)

/** Fila resumida por hito: cuantos comentarios tiene y si el ultimo lo escribio un docente. */
data class ResumenComentariosFila(val hitoId: Long, val cantidad: Int, val ultimoEsDocente: Boolean)

// Consultas de la tabla comentarios
@Dao
interface ComentarioDao {

    // Comentarios de un hito, del mas antiguo al mas nuevo
    @Query("SELECT * FROM comentarios WHERE hitoId = :hitoId ORDER BY fechaEpochMillis ASC, id ASC")
    fun observarDe(hitoId: Long): Flow<List<ComentarioEntity>>

    /** Para cada hito: cantidad de comentarios y quien escribio el ultimo. */
    @Query(
        "SELECT c.hitoId AS hitoId, COUNT(*) AS cantidad, " +
            "(SELECT u.esDocente FROM comentarios u WHERE u.hitoId = c.hitoId " +
            " ORDER BY u.fechaEpochMillis DESC, u.id DESC LIMIT 1) AS ultimoEsDocente " +
            "FROM comentarios c GROUP BY c.hitoId"
    )
    // Cuantos comentarios tiene cada hito y si el ultimo es de un docente
    fun observarResumen(): Flow<List<ResumenComentariosFila>>

    // Guarda un comentario nuevo
    @Insert
    suspend fun insertar(comentario: ComentarioEntity): Long

    // Borra un comentario
    @Delete
    suspend fun eliminar(comentario: ComentarioEntity)
}

private val zona: ZoneId get() = ZoneId.systemDefault()

// Fila de Room -> modelo de la app
fun ComentarioEntity.aModelo() = Comentario(
    id = id,
    hitoId = hitoId,
    autorNombre = autorNombre,
    autorCorreo = autorCorreo,
    autorRol = autorRol,
    esDocente = esDocente,
    texto = texto,
    fecha = LocalDateTime.ofInstant(Instant.ofEpochMilli(fechaEpochMillis), zona),
    adjunto = if (adjuntoRuta == null) null else Adjunto(
        id = id,
        nombreArchivo = adjuntoNombre.orEmpty(),
        tipoMime = adjuntoMime ?: "application/octet-stream",
        tipo = TipoAdjunto.desdeCodigo(adjuntoTipo),
        tamanoBytes = adjuntoBytes ?: 0L,
        ruta = adjuntoRuta
    )
)

// Modelo de la app -> fila de Room
fun Comentario.aEntidad() = ComentarioEntity(
    id = id,
    hitoId = hitoId,
    autorNombre = autorNombre,
    autorCorreo = autorCorreo,
    autorRol = autorRol,
    esDocente = esDocente,
    texto = texto,
    fechaEpochMillis = fecha.atZone(zona).toInstant().toEpochMilli(),
    adjuntoNombre = adjunto?.nombreArchivo,
    adjuntoMime = adjunto?.tipoMime,
    adjuntoTipo = adjunto?.tipo?.name,
    adjuntoBytes = adjunto?.tamanoBytes,
    adjuntoRuta = adjunto?.ruta
)
