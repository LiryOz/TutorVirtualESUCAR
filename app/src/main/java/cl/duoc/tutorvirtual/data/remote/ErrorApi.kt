package cl.duoc.tutorvirtual.data.remote

import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException

/**
 * Errores de red convertidos en excepciones propias del dominio (IL 1.3: manejo de excepciones).
 * HERENCIA: todas extienden ErrorApi. POLIMORFISMO: cada una entrega su propio [mensajeUsuario].
 * El ViewModel solo muestra `error.mensajeUsuario`, sin preguntar qué tipo de error fue.
 */
sealed class ErrorApi(mensaje: String, causa: Throwable? = null) : Exception(mensaje, causa) {

    abstract val mensajeUsuario: String

    /** Backend apagado, IP equivocada, otra red WiFi o tiempo de espera agotado. */
    class SinConexion(causa: Throwable? = null) : ErrorApi("Sin conexión", causa) {
        override val mensajeUsuario =
            "No se pudo conectar con el backend. Revisa que el notebook esté encendido, en la misma red WiFi " +
                "y que la IP en \"Configurar servidor\" sea correcta."
    }

    /** 401: token vencido o credenciales malas. */
    class NoAutorizado(private val detalle: String?) : ErrorApi(detalle ?: "No autorizado") {
        override val mensajeUsuario get() = detalle ?: "Tu sesión expiró. Inicia sesión nuevamente."
    }

    /** 403: el rol no alcanza. */
    class SinPermiso(private val detalle: String?) : ErrorApi(detalle ?: "Sin permiso") {
        override val mensajeUsuario get() = detalle ?: "Tu rol no tiene permiso para esta acción."
    }

    /** 400/404/409...: el servidor explica qué pasó (ej: "Ya existe una cuenta con ese correo"). */
    class Validacion(override val mensajeUsuario: String, val campos: Map<String, String> = emptyMap()) :
        ErrorApi(mensajeUsuario)

    /** 5xx u otro error inesperado. */
    class Servidor(codigo: Int?) : ErrorApi("Error del servidor ($codigo)") {
        override val mensajeUsuario = "El servidor tuvo un problema. Inténtalo en unos minutos."
    }

    companion object {
        private val gson = Gson()

        /** Traduce cualquier excepción de Retrofit/OkHttp a un ErrorApi. */
        fun desde(e: Throwable): ErrorApi = when (e) {
            is ErrorApi -> e
            is HttpException -> {
                val cuerpo = try {
                    e.response()?.errorBody()?.string()?.let { gson.fromJson(it, ErrorDto::class.java) }
                } catch (ex: Exception) {
                    null
                }
                when (e.code()) {
                    401 -> NoAutorizado(cuerpo?.mensaje)
                    403 -> SinPermiso(cuerpo?.mensaje)
                    in 400..499 -> Validacion(cuerpo?.mensaje ?: "Solicitud no válida", cuerpo?.campos.orEmpty())
                    else -> Servidor(e.code())
                }
            }
            is IOException -> SinConexion(e)
            else -> Servidor(null)
        }
    }
}

/** Ejecuta una llamada a la API y convierte cualquier fallo en [ErrorApi]. */
suspend fun <T> llamarApi(bloque: suspend () -> T): T =
    try {
        bloque()
    } catch (e: Throwable) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        throw ErrorApi.desde(e)
    }

/** Mensaje listo para mostrar al usuario de cualquier excepción. */
val Throwable.mensajeUsuario: String
    get() = (this as? ErrorApi)?.mensajeUsuario ?: (message ?: "Ocurrió un error inesperado")
