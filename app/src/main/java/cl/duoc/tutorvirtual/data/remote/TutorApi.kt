package cl.duoc.tutorvirtual.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Endpoints del backend propio (Spring Boot en el notebook). Retrofit genera la implementación.
 * El token JWT lo agrega automáticamente [InterceptorToken] en cada llamada.
 */
interface TutorApi {

    /** Sirve para probar si el celular llega al notebook (botón "Probar conexión"). */
    @GET("api/v1/salud")
    suspend fun salud(): MensajeDto

    // ---------- Autenticación (públicos) ----------
    @POST("api/v1/auth/iniciar-sesion")
    suspend fun iniciarSesion(@Body body: LoginRequest): SesionResponse

    @POST("api/v1/auth/registro")
    suspend fun registrar(@Body body: RegistroRequest): SesionResponse

    @POST("api/v1/auth/recuperar")
    suspend fun recuperar(@Body body: RecuperarRequest): RecuperarResponse

    @POST("api/v1/auth/restablecer")
    suspend fun restablecer(@Body body: RestablecerRequest): MensajeDto

    // ---------- Perfil propio ----------
    @GET("api/v1/usuarios/me")
    suspend fun miPerfil(): UsuarioDto

    @PUT("api/v1/usuarios/me")
    suspend fun actualizarPerfil(@Body body: ActualizarPerfilRequest): UsuarioDto

    @PUT("api/v1/usuarios/me/password")
    suspend fun cambiarPassword(@Body body: CambiarPasswordRequest): MensajeDto

    // ---------- Administración (ADMIN) ----------
    @GET("api/v1/usuarios")
    suspend fun listarUsuarios(): List<UsuarioDto>

    @POST("api/v1/usuarios")
    suspend fun crearUsuario(@Body body: CrearUsuarioRequest): UsuarioDto

    @PUT("api/v1/usuarios/{id}/rol")
    suspend fun cambiarRol(@Path("id") id: Long, @Body body: CambiarRolRequest): UsuarioDto

    @DELETE("api/v1/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Long): MensajeDto

    // ---------- Calendario académico ----------
    @GET("api/v1/calendario")
    suspend fun listarEventos(): List<EventoDto>

    @POST("api/v1/calendario")
    suspend fun crearEvento(@Body body: EventoRequest): EventoDto

    @PUT("api/v1/calendario/{id}")
    suspend fun actualizarEvento(@Path("id") id: Long, @Body body: EventoRequest): EventoDto

    @DELETE("api/v1/calendario/{id}")
    suspend fun eliminarEvento(@Path("id") id: Long): MensajeDto
}

/** API EXTERNA pública (no es nuestra): feriados de Chile. https://date.nager.at */
interface FeriadosApi {
    @GET("api/v3/PublicHolidays/{anio}/CL")
    suspend fun feriadosDeChile(@Path("anio") anio: Int): List<FeriadoDto>
}
