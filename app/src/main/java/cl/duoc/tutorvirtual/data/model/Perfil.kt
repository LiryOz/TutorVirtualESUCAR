package cl.duoc.tutorvirtual.data.model

/**
 * Los 4 roles del sistema (los asigna el backend; vienen dentro de la sesión).
 *
 * POO (IE 1.3.1):
 *  - HERENCIA: Rol -> Docente -> ProfesorGuia / Administrador  (y Estudiante, Visita).
 *  - POLIMORFISMO: cada subclase sobrescribe sus permisos; la UI solo pregunta
 *    `rol.puedeEditarCalendario` sin saber qué rol concreto es.
 */
sealed class Rol(val codigo: String, val etiqueta: String) {

    /** Puede crear, editar y eliminar actividades del calendario académico. */
    open val puedeEditarCalendario: Boolean = false

    /** Puede publicar tareas y subir material (PDF, Word, imágenes). */
    open val puedePublicarTareas: Boolean = false

    /** Puede modificar tareas de OTROS docentes (no solo las propias). */
    open val puedeGestionarTodasLasTareas: Boolean = false

    /** Regla del caso: solo un docente marca un hito como "Aprobado". */
    open val puedeAprobarHitos: Boolean = false

    /** Puede ver usuarios y cambiarles el rol. */
    open val puedeAdministrarUsuarios: Boolean = false

    /** Puede modificar algo (su perfil, contraseña, hitos...). Solo la Visita NO puede. */
    open val puedeModificarDatos: Boolean = true

    /** Descripción de lo que puede hacer (se muestra en el perfil). */
    abstract fun describirPrivilegios(): String

    /** ¿Puede modificar una tarea publicada por [autorCorreo]? (el profesor solo las suyas) */
    open fun puedeEditarTarea(autorCorreo: String, miCorreo: String): Boolean =
        puedeGestionarTodasLasTareas || (puedePublicarTareas && autorCorreo.equals(miCorreo, ignoreCase = true))

    data object Estudiante : Rol("ESTUDIANTE", "Estudiante") {
        override fun describirPrivilegios() =
            "Ves tareas, material y el calendario. Gestionas tus propios hitos."
    }

    /** Solo mira la app (para demostraciones): no crea, edita ni borra nada. */
    data object Visita : Rol("VISITA", "Visita") {
        override val puedeModificarDatos = false
        override fun describirPrivilegios() =
            "Modo demostración: puedes recorrer toda la app, pero no modificar nada."
    }

    /** Clase intermedia: lo que comparten todos los docentes. */
    sealed class Docente(codigo: String, etiqueta: String) : Rol(codigo, etiqueta) {
        override val puedeEditarCalendario = true
        override val puedePublicarTareas = true
        override val puedeAprobarHitos = true
    }

    data object ProfesorGuia : Docente("PROFESOR_GUIA", "Profesor guía") {
        override fun describirPrivilegios() =
            "Publicas tareas y material propio, editas el calendario y apruebas hitos."
    }

    data object Administrador : Docente("ADMIN", "Administrador") {
        override val puedeGestionarTodasLasTareas = true
        override val puedeAdministrarUsuarios = true
        override fun describirPrivilegios() =
            "Acceso total: tareas, calendario y administración de usuarios y roles."
    }

    companion object {
        val todos: List<Rol> get() = listOf(Estudiante, ProfesorGuia, Administrador, Visita)

        /** Convierte el texto que manda el backend ("PROFESOR_GUIA") en el objeto. */
        fun desdeCodigo(codigo: String?): Rol = todos.firstOrNull { it.codigo == codigo } ?: Estudiante
    }
}

/** Asignaturas del caso: Trabajo de Título I, II y III. */
enum class Asignatura(val etiqueta: String) {
    TT1("Trabajo de Título I"),
    TT2("Trabajo de Título II"),
    TT3("Trabajo de Título III");

    companion object {
        fun desdeCodigo(codigo: String?): Asignatura? = entries.find { it.name == codigo }
    }
}

/**
 * Usuario con sesión iniciada. Los datos vienen del backend y se guardan en
 * DataStore para mostrarlos sin conexión. La foto es solo local (recurso nativo).
 */
data class Perfil(
    val id: Long = 0,
    val nombre: String = "",
    val rut: String = "",
    val correo: String = "",
    val asignatura: Asignatura? = null,
    val profesorGuia: String = "",
    val rol: Rol = Rol.Estudiante,
    val foto: String? = null
) {
    val estaCompleto: Boolean
        get() = nombre.isNotBlank() && (rol != Rol.Estudiante || asignatura != null)
}

/** Ajustes de la app (se guardan en DataStore). */
data class Ajustes(
    val recordatorios: Boolean = true,   // notificaciones de fechas límite
    val textoGrande: Boolean = false     // accesibilidad
)
