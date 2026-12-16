package cl.duoc.tutorvirtual.data.local.room

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate

/**
 * Base de datos local SQLite de la app (2.5.1 Room: @Database).
 *  - hitos: entregas propias del estudiante.
 *  - material_hitos: archivos (PDF, Word, fotos) que el profesor deja en cada hito.
 *  - comentarios: conversacion de cada hito.
 *  - eventos: COPIA del calendario del backend, para verlo sin conexion.
 */
@Database(
    entities = [HitoEntity::class, EventoEntity::class, MaterialEntity::class, ComentarioEntity::class],
    version = 5,
    exportSchema = false
)
// Clase de la base de datos: Room genera el codigo
abstract class AppDatabase : RoomDatabase() {

    // Acceso a la tabla de hitos
    abstract fun hitoDao(): HitoDao
    // Acceso a la copia del calendario
    abstract fun eventoDao(): EventoDao
    // Acceso al material de los hitos
    abstract fun materialDao(): MaterialDao
    // Acceso a los comentarios
    abstract fun comentarioDao(): ComentarioDao

    companion object {
        // Guardamos la base creada para no abrirla dos veces
        private var instancia: AppDatabase? = null

        /** Devuelve siempre la MISMA base de datos (se crea solo la primera vez). */
        fun obtener(context: Context): AppDatabase {
            if (instancia == null) {
                instancia = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tutor_virtual.db"           // nombre del archivo dentro del telefono
                )
                    .addCallback(DatosIniciales)
                    .addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5)
                    .build()
            }
            return instancia!!
        }
    }

    /*
     * MIGRACIONES: cuando cambian las tablas se sube la "version" y se explica a Room como
     * pasar de la version vieja a la nueva SIN borrar los hitos que el usuario ya tenia.
     */

    /** Version 1 -> 2: se agrega la tabla del calendario. */
    private object MIGRACION_1_2 : Migration(1, 2) {
        // SQL que se ejecuta al actualizar la app
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `eventos` (`id` INTEGER NOT NULL, `titulo` TEXT NOT NULL, " +
                    "`descripcion` TEXT, `inicioEpochDay` INTEGER NOT NULL, `finEpochDay` INTEGER NOT NULL, " +
                    "`categoria` TEXT NOT NULL, `actualizadoPor` TEXT, PRIMARY KEY(`id`))"
            )
        }
    }

    /** Version 2 -> 3: las tareas pasan a guardarse en el celular, con su tabla de adjuntos. */
    private object MIGRACION_2_3 : Migration(2, 3) {
        // SQL que se ejecuta al actualizar la app
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP TABLE IF EXISTS `tareas`")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `tareas` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`titulo` TEXT NOT NULL, `descripcion` TEXT NOT NULL, `asignatura` TEXT NOT NULL, " +
                    "`fechaEntregaEpochDay` INTEGER, `autorCorreo` TEXT NOT NULL, `autorNombre` TEXT NOT NULL)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `adjuntos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`tareaId` INTEGER NOT NULL, `nombreArchivo` TEXT NOT NULL, `tipoMime` TEXT NOT NULL, " +
                    "`tipo` TEXT NOT NULL, `tamanoBytes` INTEGER NOT NULL, `ruta` TEXT NOT NULL)"
            )
        }
    }

    /** Version 3 -> 4: conversacion de cada hito (comentarios con archivo opcional). */
    private object MIGRACION_3_4 : Migration(3, 4) {
        // SQL que se ejecuta al actualizar la app
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `comentarios` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`hitoId` INTEGER NOT NULL, `autorNombre` TEXT NOT NULL, `autorCorreo` TEXT NOT NULL, " +
                    "`autorRol` TEXT NOT NULL, `esDocente` INTEGER NOT NULL, `texto` TEXT NOT NULL, " +
                    "`fechaEpochMillis` INTEGER NOT NULL, `adjuntoNombre` TEXT, `adjuntoMime` TEXT, " +
                    "`adjuntoTipo` TEXT, `adjuntoBytes` INTEGER, `adjuntoRuta` TEXT)"
            )
        }
    }

    /**
     * Version 4 -> 5: se quitan las tareas (eran lo mismo que los hitos) y el material
     * del profesor pasa a guardarse dentro de cada hito. Los hitos y comentarios no se tocan.
     */
    private object MIGRACION_4_5 : Migration(4, 5) {
        // SQL que se ejecuta al actualizar la app
        override fun migrate(db: SupportSQLiteDatabase) {
            // tabla nueva con el material de cada hito
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `material_hitos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`hitoId` INTEGER NOT NULL, `nombreArchivo` TEXT NOT NULL, `tipoMime` TEXT NOT NULL, " +
                    "`tipo` TEXT NOT NULL, `tamanoBytes` INTEGER NOT NULL, `ruta` TEXT NOT NULL, " +
                    "`autorNombre` TEXT NOT NULL)"
            )
            // se borran las tablas viejas de tareas
            db.execSQL("DROP TABLE IF EXISTS `adjuntos`")
            db.execSQL("DROP TABLE IF EXISTS `tareas`")
        }
    }

    /**
     * Se ejecuta UNA sola vez, cuando la base se crea por primera vez:
     * carga 4 hitos de ejemplo para que la app no parta vacia.
     */
    private object DatosIniciales : Callback() {
        // Primera vez: se insertan los hitos de ejemplo
        override fun onCreate(db: SupportSQLiteDatabase) {
            val hoy = LocalDate.now()
            agregarHito(db, "Avance 1: Planteamiento del problema", hoy.plusDays(5), "EN_DESARROLLO")
            agregarHito(db, "Avance 2: Marco teórico", hoy.plusDays(20), "POR_INICIAR")
            agregarHito(db, "Avance 3: Metodología", hoy.plusDays(35), "POR_INICIAR")
            agregarHito(db, "Informe final", hoy.plusDays(60), "POR_INICIAR")
        }

        /** Inserta una fila en la tabla "hitos" (las claves son los nombres de las columnas). */
        private fun agregarHito(db: SupportSQLiteDatabase, titulo: String, fecha: LocalDate, estado: String) {
            val fila = ContentValues()
            fila.put("titulo", titulo)
            fila.put("descripcion", "Entrega definida por el profesor guía para esta etapa del trabajo de título.")
            fila.put("formatoRequerido", "Documento Word o PDF, norma APA 7")
            fila.put("fechaLimiteEpochDay", fecha.toEpochDay())
            fila.put("estado", estado)
            fila.putNull("fotoEvidencia")
            db.insert("hitos", SQLiteDatabase.CONFLICT_REPLACE, fila)
        }
    }
}
