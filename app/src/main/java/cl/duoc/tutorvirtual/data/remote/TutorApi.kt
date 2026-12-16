package cl.duoc.tutorvirtual.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Endpoints del backend propio (Spring Boot en el notebook). Retrofit genera la implementacion.
 * El token JWT lo agrega automaticamente [InterceptorToken] en cada llamada.
 */
interface TutorApi {

    /** Sirve para probar si el celular llega al notebook (boton "Probar conexion"). */
    @GET("api/v1/salud")
    suspend fun salud(): MensajeDto

    // ---------- Autenticacion (publicos) ----------
    @POST("api/v1/auth/iniciar-sesion")
    suspend fun iniciarSesion(@Body body: LoginRequest): SesionResponse

    // Crea una cuenta
    @POST("api/v1/auth/registro")
    suspend fun registrar(@Body body: RegistroRequest): SesionResponse

    // Pide el codigo para recuperar la contrasena
    @POST("api/v1/auth/recuperar")
    suspend fun recuperar(@Body body: RecuperarRequest): RecuperarResponse

    // Cambia la contrasena con el codigo
    @POST("api/v1/auth/restablecer")
    suspend fun restablecer(@Body body: RestablecerRequest): MensajeDto

    // ---------- Perfil propio ----------
    @GET("api/v1/usuarios/me")
    suspend fun miPerfil(): UsuarioDto

    // Guarda el perfil propio
    @PUT("api/v1/usuarios/me")
    suspend fun actualizarPerfil(@Body body: ActualizarPerfilRequest): UsuarioDto

    // Cambia la contrasena propia
    @PUT("api/v1/usuarios/me/password")
    suspend fun cambiarPassword(@Body body: CambiarPasswordRequest): MensajeDto

    // ---------- Administracion (ADMIN) ----------
    @GET("api/v1/usuarios")
    suspend fun listarUsuarios(): List<UsuarioDto>

    // El admin crea un usuario
    @POST("api/v1/usuarios")
    suspend fun crearUsuario(@Body body: CrearUsuarioRequest): UsuarioDto

    // El admin cambia el rol de un usuario
    @PUT("api/v1/usuarios/{id}/rol")
    suspend fun cambiarRol(@Path("id") id: Long, @Body body: CambiarRolRequest): UsuarioDto

    // El admin borra un usuario
    @DELETE("api/v1/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Long): MensajeDto

    // ---------- Calendario academico ----------
    @GET("api/v1/calendario")
    suspend fun listarEventos(): List<EventoDto>

    // Crea una actividad del calendario
    @POST("api/v1/calendario")
    suspend fun crearEvento(@Body body: EventoRequest): EventoDto

    // Edita una actividad del calendario
    @PUT("api/v1/calendario/{id}")
    suspend fun actualizarEvento(@Path("id") id: Long, @Body body: EventoRequest): EventoDto

    // Borra una actividad del calendario
    @DELETE("api/v1/calendario/{id}")
    suspend fun eliminarEvento(@Path("id") id: Long): MensajeDto

    // ---------- Avisos masivos (los publican profesor y admin) ----------
    @GET("api/v1/avisos")
    suspend fun listarAvisos(): List<AvisoDto>

    // Publica un aviso para todos los estudiantes
    @POST("api/v1/avisos")
    suspend fun publicarAviso(@Body body: AvisoRequest): AvisoDto

    // Borra un aviso
    @DELETE("api/v1/avisos/{id}")
    suspend fun eliminarAviso(@Path("id") id: Long): MensajeDto
}

/** API EXTERNA publica (no es nuestra): feriados de Chile. https://date.nager.at */
interface FeriadosApi {
    // Feriados de Chile del anio pedido
    @GET("api/v3/PublicHolidays/{anio}/CL")
    suspend fun feriadosDeChile(@Path("anio") anio: Int): List<FeriadoDto>
}
