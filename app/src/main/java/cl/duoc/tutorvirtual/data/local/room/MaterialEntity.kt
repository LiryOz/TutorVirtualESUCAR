package cl.duoc.tutorvirtual.data.local.room

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import kotlinx.coroutines.flow.Flow

/**
 * Tabla "material_hitos": archivos (PDF, Word o imagen) que el profesor deja en un hito.
 * El archivo en si esta en la carpeta privada de la app; aqui solo se guarda su [ruta].
 */
@Entity(tableName = "material_hitos")
data class MaterialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hitoId: Long,              // a que hito pertenece
    val nombreArchivo: String,
    val tipoMime: String,
    val tipo: String,              // PDF, WORD o IMAGEN
    val tamanoBytes: Long,
    val ruta: String,
    val autorNombre: String        // profesor que lo subio
)

// Pasa de la fila de la tabla al modelo que usa la app
fun MaterialEntity.aModelo() =
    Adjunto(id, nombreArchivo, tipoMime, TipoAdjunto.desdeCodigo(tipo), tamanoBytes, ruta, autorNombre)

/** Consultas de la tabla material_hitos. */
@Dao
interface MaterialDao {

    // Material de un hito, el mas antiguo primero
    @Query("SELECT * FROM material_hitos WHERE hitoId = :hitoId ORDER BY id ASC")
    fun observarDe(hitoId: Long): Flow<List<MaterialEntity>>

    // Todo el material (para contar cuantos archivos tiene cada hito en la lista)
    @Query("SELECT * FROM material_hitos")
    fun observarTodo(): Flow<List<MaterialEntity>>

    // Cuantos archivos hay en total
    @Query("SELECT COUNT(*) FROM material_hitos")
    suspend fun contar(): Int

    // Guarda una fila nueva y devuelve su id
    @Insert
    suspend fun insertar(material: MaterialEntity): Long

    // Borra una fila
    @Query("DELETE FROM material_hitos WHERE id = :id")
    suspend fun eliminar(id: Long)
}
