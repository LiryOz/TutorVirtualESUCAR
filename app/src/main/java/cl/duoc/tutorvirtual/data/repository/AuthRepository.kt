package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.remote.ActualizarPerfilRequest
import cl.duoc.tutorvirtual.data.remote.CambiarPasswordRequest
import cl.duoc.tutorvirtual.data.remote.LoginRequest
import cl.duoc.tutorvirtual.data.remote.RecuperarRequest
import cl.duoc.tutorvirtual.data.remote.RegistroRequest
import cl.duoc.tutorvirtual.data.remote.RestablecerRequest
import cl.duoc.tutorvirtual.data.remote.SesionResponse
import cl.duoc.tutorvirtual.data.remote.TutorApi
import cl.duoc.tutorvirtual.data.remote.llamarApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Datos del formulario de registro. */
data class DatosRegistro(
    val nombre: String,
    val rut: String,
    val correo: String,
    val password: String,
    val asignatura: Asignatura?,
    val profesorGuia: String
)

/** Resultado del paso 1 de "Olvidé mi contraseña". */
data class ResultadoRecuperacion(val mensaje: String, val codigoDemo: String?)

/**
 * Usuarios y contraseñas: SIEMPRE se validan en Spring Boot.
 * El celular solo guarda el token JWT que devuelve el servidor.
 * Es una interfaz para poder usar una versión falsa en las pruebas unitarias.
 */
interface AuthRepository {
    val perfil: Flow<Perfil>
    /** Dirección del backend (IP del notebook en la red WiFi). */
    val servidor: Flow<String>
    suspend fun cambiarServidor(url: String)
    /** Llama a /api/v1/salud. Si no hay respuesta lanza ErrorApi.SinConexion. */
    suspend fun probarConexion()
    suspend fun iniciarSesion(correo: String, password: String): Perfil
    suspend fun registrar(datos: DatosRegistro): Perfil
    suspend fun solicitarRecuperacion(correo: String): ResultadoRecuperacion
    suspend fun restablecer(correo: String, codigo: String, nuevaPassword: String): String
    suspend fun actualizarPerfil(nombre: String, rut: String, asignatura: Asignatura?, profesorGuia: String): Perfil
    suspend fun cambiarPassword(actual: String, nueva: String): String
    /** Trae el perfil del servidor (ej: si un ADMIN le cambió el rol). */
    suspend fun refrescarPerfil()
    suspend fun cerrarSesion()
}

class AuthRepositoryRemoto(
    private val api: TutorApi,
    private val preferencias: PreferenciasRepository
) : AuthRepository {

    override val perfil: Flow<Perfil> = preferencias.perfil

    override val servidor: Flow<String> = preferencias.servidor

    override suspend fun cambiarServidor(url: String) = preferencias.guardarServidor(url)

    override suspend fun probarConexion() {
        llamarApi { api.salud() }
    }

    override suspend fun iniciarSesion(correo: String, password: String): Perfil =
        guardar(llamarApi { api.iniciarSesion(LoginRequest(correo.trim(), password)) })

    override suspend fun registrar(datos: DatosRegistro): Perfil = guardar(
        llamarApi {
            api.registrar(
                RegistroRequest(
                    nombre = datos.nombre.trim(),
                    rut = datos.rut.trim().uppercase(),
                    correo = datos.correo.trim(),
                    password = datos.password,
                    asignatura = datos.asignatura?.name,
                    profesorGuia = datos.profesorGuia.trim()
                )
            )
        }
    )

    override suspend fun solicitarRecuperacion(correo: String): ResultadoRecuperacion {
        val r = llamarApi { api.recuperar(RecuperarRequest(correo.trim())) }
        return ResultadoRecuperacion(r.mensaje, r.codigoDemo)
    }

    override suspend fun restablecer(correo: String, codigo: String, nuevaPassword: String): String =
        llamarApi { api.restablecer(RestablecerRequest(correo.trim(), codigo.trim(), nuevaPassword)) }.mensaje

    override suspend fun actualizarPerfil(
        nombre: String, rut: String, asignatura: Asignatura?, profesorGuia: String
    ): Perfil {
        val dto = llamarApi {
            api.actualizarPerfil(
                ActualizarPerfilRequest(nombre.trim(), rut.trim().uppercase(), asignatura?.name, profesorGuia.trim())
            )
        }
        val nuevo = dto.aPerfil(foto = preferencias.perfil.first().foto)
        preferencias.guardarPerfil(nuevo)
        return nuevo
    }

    override suspend fun cambiarPassword(actual: String, nueva: String): String =
        llamarApi { api.cambiarPassword(CambiarPasswordRequest(actual, nueva)) }.mensaje

    override suspend fun refrescarPerfil() {
        val dto = llamarApi { api.miPerfil() }
        preferencias.guardarPerfil(dto.aPerfil(foto = preferencias.perfil.first().foto))
    }

    override suspend fun cerrarSesion() = preferencias.cerrarSesion()

    private suspend fun guardar(sesion: SesionResponse): Perfil {
        val perfil = sesion.usuario.aPerfil(foto = preferencias.perfil.first().foto)
        preferencias.guardarSesion(sesion.token, perfil)
        return perfil
    }
}
