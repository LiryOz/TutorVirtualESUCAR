package cl.duoc.tutorvirtual.validation

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Direccion del backend que escribe el usuario en "Configurar servidor".
 * Acepta formas cortas y las completa:
 *   "192.168.1.50"           -> "http://192.168.1.50:8080/"
 *   "192.168.1.50:9090"      -> "http://192.168.1.50:9090/"
 *   "http://10.0.2.2:8080"   -> "http://10.0.2.2:8080/"
 */
object ServidorValidator {

    const val PUERTO_POR_DEFECTO = 8080

    /** Devuelve la direccion completa, o null si no es valida. */
    fun normalizar(texto: String): String? {
        var t = texto.trim().removeSuffix("/")
        if (t.isEmpty() || t.contains(" ")) return null
        if (!t.startsWith("http://") && !t.startsWith("https://")) t = "http://$t"

        val url = t.toHttpUrlOrNull() ?: return null
        // Si no escribio puerto, se usa el 8080 del backend (con https se usa el 443 estandar)
        val escribioPuerto = t.substringAfter("://").contains(":")
        val puerto = if (escribioPuerto || url.scheme == "https") url.port else PUERTO_POR_DEFECTO
        return "${url.scheme}://${url.host}:$puerto/"
    }

    // Revisa que la direccion del servidor sea valida
    fun validar(texto: String): String? = when {
        texto.isBlank() -> "Escribe la IP del notebook (ej: 192.168.1.50)"
        normalizar(texto) == null -> "Dirección no válida"
        else -> null
    }
}
