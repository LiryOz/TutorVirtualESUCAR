package cl.duoc.tutorvirtual.data.local.room

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Tarea
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Tabla "tareas" (en el celular). */
@Entity(tableName = "tareas")
data class TareaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val descripcion: String,
    val asignatura: String,
    val fechaEntregaEpochDay: Long?,
    val autorCorreo: String,
    val autorNombre: String
)

/**
 * Tabla "adjuntos": los datos de cada archivo.
 * El archivo en sí (PDF, Word, foto) está en la carpeta privada de la app; aquí solo se guarda su [ruta].
 */
@Entity(tableName = "adjuntos")
data class AdjuntoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tareaId: Long,
    val nombreArchivo: String,
    val tipoMime: String,
    val tipo: String,
    val tamanoBytes: Long,
    val ruta: String
)

// ---------- Conversiones entre tablas y modelos ----------

fun TareaEntity.aModelo(adjuntos: List<Adjunto>) = Tarea(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    asignatura = Asignatura.desdeCodigo(asignatura) ?: Asignatura.TT1,
    fechaEntrega = fechaEntregaEpochDay?.let { LocalDate.ofEpochDay(it) },
    autorCorreo = autorCorreo,
    autorNombre = autorNombre,
    adjuntos = adjuntos
)

fun Tarea.aEntidad() = TareaEntity(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    asignatura = asignatura.name,
    fechaEntregaEpochDay = fechaEntrega?.toEpochDay(),
    autorCorreo = autorCorreo,
    autorNombre = autorNombre
)

fun AdjuntoEntity.aModelo() =
    Adjunto(id, nombreArchivo, tipoMime, TipoAdjunto.desdeCodigo(tipo), tamanoBytes, ruta)

/** Operaciones CRUD de tareas y adjuntos. */
@Dao
interface TareaDao {

    @Query("SELECT * FROM tareas ORDER BY asignatura ASC, id DESC")
    fun observarTareas(): Flow<List<TareaEntity>>

    @Query("SELECT * FROM adjuntos ORDER BY id ASC")
    fun observarAdjuntos(): Flow<List<AdjuntoEntity>>

    @Query("SELECT * FROM adjuntos WHERE tareaId = :tareaId")
    suspend fun adjuntosDe(tareaId: Long): List<AdjuntoEntity>

    @Query("SELECT COUNT(*) FROM tareas")
    suspend fun contarTareas(): Int

    @Insert
    suspend fun insertarTarea(tarea: TareaEntity): Long

    @Update
    suspend fun actualizarTarea(tarea: TareaEntity)

    @Query("DELETE FROM tareas WHERE id = :id")
    suspend fun eliminarTarea(id: Long)

    @Insert
    suspend fun insertarAdjunto(adjunto: AdjuntoEntity): Long

    @Query("DELETE FROM adjuntos WHERE id = :id")
    suspend fun eliminarAdjunto(id: Long)

    @Query("DELETE FROM adjuntos WHERE tareaId = :tareaId")
    suspend fun eliminarAdjuntosDe(tareaId: Long)
}
