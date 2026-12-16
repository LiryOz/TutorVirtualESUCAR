package cl.duoc.tutorvirtual.data.model

/**
 * Los 4 roles del sistema (los asigna el backend; vienen dentro de la sesion).
 *
 * POO (IE 1.3.1):
 *  - HERENCIA: Rol -> Docente -> ProfesorGuia / Administrador  (y Estudiante, Visita).
 *  - POLIMORFISMO: cada subclase sobrescribe sus permisos; la UI solo pregunta
 *    `rol.puedeEditarCalendario` sin saber que rol concreto es.
 */
sealed class Rol(val codigo: String, val etiqueta: String) {

    /** Puede crear, editar y eliminar actividades del calendario academico. */
    open val puedeEditarCalendario: Boolean = false

    /** Puede dejar material en los hitos (PDF, Word o imagen). */
    open val puedeSubirMaterial: Boolean = false

    /** Puede publicar avisos masivos para los estudiantes. */
    open val puedePublicarAvisos: Boolean = false

    /** Puede borrar avisos de OTROS docentes (no solo los propios). */
    open val puedeBorrarTodosLosAvisos: Boolean = false

    /** Regla del caso: solo un docente marca un hito como "Aprobado". */
    open val puedeAprobarHitos: Boolean = false

    /** Puede ver usuarios y cambiarles el rol. */
    open val puedeAdministrarUsuarios: Boolean = false

    /** Puede modificar algo (su perfil, contraseña, hitos...). Solo la Visita NO puede. */
    open val puedeModificarDatos: Boolean = true

    /** Descripcion de lo que puede hacer (se muestra en el perfil). */
    abstract fun describirPrivilegios(): String

    /** Puede borrar el aviso publicado por [autorCorreo]? (el profesor solo los suyos, el admin todos) */
    open fun puedeBorrarAviso(autorCorreo: String, miCorreo: String): Boolean =
        puedeBorrarTodosLosAvisos || (puedePublicarAvisos && autorCorreo.equals(miCorreo, ignoreCase = true))

    // Estudiante: gestiona sus hitos y lee lo demas
    data object Estudiante : Rol("ESTUDIANTE", "Estudiante") {
        // Texto que se muestra en el perfil
        override fun describirPrivilegios() =
            "Gestionas tus hitos, ves el material del profesor, los avisos y el calendario."
    }

    /** Solo mira la app (para demostraciones): no crea, edita ni borra nada. */
    data object Visita : Rol("VISITA", "Visita") {
        override val puedeModificarDatos = false
        // Texto que se muestra en el perfil
        override fun describirPrivilegios() =
            "Modo demostración: puedes recorrer toda la app, pero no modificar nada."
    }

    /** Clase intermedia: lo que comparten todos los docentes. */
    sealed class Docente(codigo: String, etiqueta: String) : Rol(codigo, etiqueta) {
        override val puedeEditarCalendario = true
        override val puedeSubirMaterial = true
        override val puedePublicarAvisos = true
        override val puedeAprobarHitos = true
    }

    // Profesor guia: sube material, publica avisos y aprueba hitos
    data object ProfesorGuia : Docente("PROFESOR_GUIA", "Profesor guía") {
        // Texto que se muestra en el perfil
        override fun describirPrivilegios() =
            "Subes material a los hitos, publicas avisos, editas el calendario y apruebas hitos."
    }

    // Administrador: todo lo del docente + usuarios y roles
    data object Administrador : Docente("ADMIN", "Administrador") {
        override val puedeBorrarTodosLosAvisos = true
        override val puedeAdministrarUsuarios = true
        // Texto que se muestra en el perfil
        override fun describirPrivilegios() =
            "Acceso total: material, avisos, calendario y administración de usuarios y roles."
    }

    companion object {
        val todos: List<Rol> get() = listOf(Estudiante, ProfesorGuia, Administrador, Visita)

        /** Convierte el texto que manda el backend ("PROFESOR_GUIA") en el objeto. */
        fun desdeCodigo(codigo: String?): Rol = todos.firstOrNull { it.codigo == codigo } ?: Estudiante
    }
}

/** Asignaturas del caso: Trabajo de Titulo I, II y III. */
enum class Asignatura(val etiqueta: String) {
    TT1("Trabajo de Título I"),
    TT2("Trabajo de Título II"),
    TT3("Trabajo de Título III");

    companion object {
        // Convierte el texto guardado ("TT1") en la asignatura
        fun desdeCodigo(codigo: String?): Asignatura? = entries.find { it.name == codigo }
    }
}

/**
 * Usuario con sesion iniciada. Los datos vienen del backend y se guardan en
 * DataStore para mostrarlos sin conexion. La foto es solo local (recurso nativo).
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
    val recordatorios: Boolean = true,   // notificaciones de fechas limite
    val textoGrande: Boolean = false     // accesibilidad
)

/** Usuario visto por el administrador. */
data class UsuarioResumen(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: Rol
)
