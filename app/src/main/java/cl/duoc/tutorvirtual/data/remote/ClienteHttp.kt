package cl.duoc.tutorvirtual.data.remote

import cl.duoc.tutorvirtual.BuildConfig
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Se ejecuta en CADA peticion al backend y hace dos cosas:
 *  1. Cambia la direccion por la del notebook que el usuario guardo (ej: http://192.168.1.50:8080/).
 *     Asi, si cambias de red WiFi, solo cambias la IP en la app, sin volver a compilar.
 *  2. Agrega el token: "Authorization: Bearer <token>".
 * Si el backend responde 401 a una peticion que llevaba token, la sesion vencio → [alExpirar].
 */
class InterceptorBackend(
    private val obtenerServidor: suspend () -> String,
    private val obtenerToken: suspend () -> String?,
    private val alExpirar: suspend () -> Unit
) : Interceptor {
    // Se ejecuta en cada llamada: agrega el token y revisa el 401
    override fun intercept(chain: Interceptor.Chain): Response {
        // Los interceptores corren en un hilo secundario de OkHttp, por eso se puede usar runBlocking
        val servidor = runBlocking { obtenerServidor() }.toHttpUrlOrNull()
        val token = runBlocking { obtenerToken() }

        val original = chain.request()
        val url = if (servidor == null) original.url
        else original.url.newBuilder()
            .scheme(servidor.scheme)
            .host(servidor.host)
            .port(servidor.port)
            .build()

        val peticion = original.newBuilder().url(url)
        if (!token.isNullOrBlank()) peticion.header("Authorization", "Bearer $token")

        val respuesta = chain.proceed(peticion.build())
        if (respuesta.code == 401 && !token.isNullOrBlank()) {
            runBlocking { alExpirar() }
        }
        return respuesta
    }
}

/** Crea los clientes Retrofit: uno para nuestro backend y otro para la API externa de feriados. */
object ClienteHttp {

    /** Direccion inicial del backend (gradle.properties). Despues se cambia desde la pantalla de login. */
    val SERVIDOR_POR_DEFECTO: String = BuildConfig.API_BASE_URL

    // Arma Retrofit con la direccion del backend
    fun crearTutorApi(interceptor: InterceptorBackend): TutorApi {
        val cliente = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            // En Logcat (filtro "okhttp") se ven las peticiones: util para mostrar que la app llama al backend
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            // Render (plan gratuito) "duerme" el backend tras 15 min sin uso y tarda ~1 min en despertar:
            // se espera hasta 75 s la respuesta para que la primera peticion no falle.
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(75, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(SERVIDOR_POR_DEFECTO)        // se reemplaza en cada peticion por el interceptor
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TutorApi::class.java)
    }

    /** API externa publica: no lleva token ni usa la IP del notebook. */
    fun crearFeriadosApi(): FeriadosApi {
        val cliente = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl("https://date.nager.at/")
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FeriadosApi::class.java)
    }
}
