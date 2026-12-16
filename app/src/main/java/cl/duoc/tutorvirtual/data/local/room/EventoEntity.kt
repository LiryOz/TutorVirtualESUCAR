package cl.duoc.tutorvirtual.data.local.room

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import cl.duoc.tutorvirtual.data.model.CategoriaEvento
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Copia LOCAL del calendario academico. La fuente oficial es el backend;
 * esta tabla permite verlo sin internet (cache offline).
 */
@Entity(tableName = "eventos")
data class EventoEntity(
    @PrimaryKey val id: Long,
    val titulo: String,
    val descripcion: String?,
    val inicioEpochDay: Long,
    val finEpochDay: Long,
    val categoria: String,
    val actualizadoPor: String?
)

// Fila de Room -> modelo de la app
fun EventoEntity.aModelo() = EventoCalendario(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    fechaInicio = LocalDate.ofEpochDay(inicioEpochDay),
    fechaFin = LocalDate.ofEpochDay(finEpochDay),
    categoria = CategoriaEvento.desdeCodigo(categoria),
    actualizadoPor = actualizadoPor
)

// Modelo de la app -> fila de Room
fun EventoCalendario.aEntidad() = EventoEntity(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    inicioEpochDay = fechaInicio.toEpochDay(),
    finEpochDay = fechaFin.toEpochDay(),
    categoria = categoria.name,
    actualizadoPor = actualizadoPor
)

// Consultas de la tabla eventos
@Dao
interface EventoDao {
    // Todas las actividades ordenadas por fecha
    @Query("SELECT * FROM eventos ORDER BY inicioEpochDay ASC, id ASC")
    fun observarTodos(): Flow<List<EventoEntity>>

    // Una actividad por su id
    @Query("SELECT * FROM eventos WHERE id = :id")
    suspend fun obtener(id: Long): EventoEntity?

    // Inserta o reemplaza una actividad
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(evento: EventoEntity)

    // Inserta o reemplaza varias actividades
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(eventos: List<EventoEntity>)

    // Borra una actividad
    @Query("DELETE FROM eventos WHERE id = :id")
    suspend fun eliminar(id: Long)

    // Vacia la tabla
    @Query("DELETE FROM eventos")
    suspend fun borrarTodo()

    /** Reemplaza la cache completa en una sola transaccion (lo que dice el servidor manda). */
    @Transaction
    suspend fun reemplazarTodo(eventos: List<EventoEntity>) {
        borrarTodo()
        guardarTodos(eventos)
    }
}
