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
 * Copia LOCAL del calendario académico. La fuente oficial es el backend;
 * esta tabla permite verlo sin internet (caché offline).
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

fun EventoEntity.aModelo() = EventoCalendario(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    fechaInicio = LocalDate.ofEpochDay(inicioEpochDay),
    fechaFin = LocalDate.ofEpochDay(finEpochDay),
    categoria = CategoriaEvento.desdeCodigo(categoria),
    actualizadoPor = actualizadoPor
)

fun EventoCalendario.aEntidad() = EventoEntity(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    inicioEpochDay = fechaInicio.toEpochDay(),
    finEpochDay = fechaFin.toEpochDay(),
    categoria = categoria.name,
    actualizadoPor = actualizadoPor
)

@Dao
interface EventoDao {
    @Query("SELECT * FROM eventos ORDER BY inicioEpochDay ASC, id ASC")
    fun observarTodos(): Flow<List<EventoEntity>>

    @Query("SELECT * FROM eventos WHERE id = :id")
    suspend fun obtener(id: Long): EventoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(evento: EventoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(eventos: List<EventoEntity>)

    @Query("DELETE FROM eventos WHERE id = :id")
    suspend fun eliminar(id: Long)

    @Query("DELETE FROM eventos")
    suspend fun borrarTodo()

    /** Reemplaza la caché completa en una sola transacción (lo que dice el servidor manda). */
    @Transaction
    suspend fun reemplazarTodo(eventos: List<EventoEntity>) {
        borrarTodo()
        guardarTodos(eventos)
    }
}
