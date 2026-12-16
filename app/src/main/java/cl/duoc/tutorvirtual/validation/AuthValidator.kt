package cl.duoc.tutorvirtual.validation

/**
 * Reglas de los formularios de sesion (login, registro, recuperacion, cambio de contraseña).
 * Son las MISMAS reglas que aplica el backend: se validan antes para dar aviso inmediato,
 * pero la decision final la toma siempre Spring Boot.
 */
object AuthValidator {

    const val PASSWORD_MIN = 8
    const val PASSWORD_MAX = 64

    // Mismo control de correo que el perfil
    fun validarCorreo(correo: String): String? = PerfilValidator.validarCorreo(correo)

    /** En el login solo se exige que no este vacia (la regla de fortaleza aplica al crearla). */
    fun validarPasswordLogin(password: String): String? =
        if (password.isEmpty()) "Ingresa tu contraseña" else null

    /** Minimo 8 caracteres, al menos una letra y un numero. */
    fun validarPasswordNueva(password: String): String? = when {
        password.isEmpty() -> "La contraseña es obligatoria"
        password.length < PASSWORD_MIN -> "Mínimo $PASSWORD_MIN caracteres"
        password.length > PASSWORD_MAX -> "Máximo $PASSWORD_MAX caracteres"
        !password.any { it.isLetter() } -> "Debe incluir al menos una letra"
        !password.any { it.isDigit() } -> "Debe incluir al menos un número"
        else -> null
    }

    // Las dos contrasenas deben ser iguales
    fun validarConfirmacion(password: String, confirmacion: String): String? = when {
        confirmacion.isEmpty() -> "Repite la contraseña"
        confirmacion != password -> "Las contraseñas no coinciden"
        else -> null
    }

    // El codigo de recuperacion tiene 6 numeros
    fun validarCodigo(codigo: String): String? = when {
        codigo.isBlank() -> "Ingresa el código"
        codigo.trim().length != 6 || !codigo.trim().all { it.isDigit() } ->"El código tiene 6 dígitos"
        else -> null
    }

    /** Nivel de seguridad 0..3 para la barra animada del formulario. */
    fun fortaleza(password: String): Int {
        var puntos = 0
        if (password.length >= PASSWORD_MIN) puntos++
        if (password.any { it.isLetter() } && password.any { it.isDigit() }) puntos++
        if (password.length >= 12 || password.any { !it.isLetterOrDigit() }) puntos++
        return puntos
    }
}
