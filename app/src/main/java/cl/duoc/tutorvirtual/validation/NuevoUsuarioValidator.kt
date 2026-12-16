package cl.duoc.tutorvirtual.validation

import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Rol

/** Errores por campo del formulario "Nuevo usuario" (null = campo correcto). */
data class NuevoUsuarioErrores(
    val nombre: String? = null,
    val rut: String? = null,
    val correo: String? = null,
    val password: String? = null,
    val asignatura: String? = null,
    val profesorGuia: String? = null
) {
    val hayErrores: Boolean
        get() = listOf(nombre, rut, correo, password, asignatura, profesorGuia).any { it != null }
}

/**
 * Reglas del formulario con el que el ADMIN crea cuentas. Reutiliza las reglas del registro
 * y del perfil; la diferencia es que el rol se elige y, segun el rol, cambian los campos exigidos
 * (asignatura y profesor guia solo para estudiantes).
 */
object NuevoUsuarioValidator {

    // Revisa todos los campos del usuario nuevo
    fun validar(
        nombre: String,
        rut: String,
        correo: String,
        password: String,
        rol: Rol,
        asignatura: Asignatura?,
        profesorGuia: String
    ) = NuevoUsuarioErrores(
        nombre = PerfilValidator.validarNombre(nombre),
        rut = PerfilValidator.validarRut(rut),
        correo = AuthValidator.validarCorreo(correo),
        password = AuthValidator.validarPasswordNueva(password),
        asignatura = PerfilValidator.validarAsignatura(asignatura, rol),
        profesorGuia = PerfilValidator.validarProfesorGuia(profesorGuia, rol)
    )
}
