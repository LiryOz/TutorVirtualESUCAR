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

/** Resultado del paso 1 de "Olvide mi contraseña". */
data class ResultadoRecuperacion(val mensaje: String, val codigoDemo: String?)

/**
 * Usuarios y contraseñas: SIEMPRE se validan en Spring Boot.
 * El celular solo guarda el token JWT que devuelve el servidor.
 * Es una interfaz para poder usar una version falsa en las pruebas unitarias.
 */
interface AuthRepository {
    val perfil: Flow<Perfil>
    /** Direccion del backend (IP del notebook en la red WiFi). */
    val servidor: Flow<String>
    // Guarda otra direccion del backend
    suspend fun cambiarServidor(url: String)
    /** Llama a /api/v1/salud. Si no hay respuesta lanza ErrorApi.SinConexion. */
    suspend fun probarConexion()
    // Pide la sesion al backend y guarda el perfil
    suspend fun iniciarSesion(correo: String, password: String): Perfil
    // Crea una cuenta nueva de estudiante
    suspend fun registrar(datos: DatosRegistro): Perfil
    // Paso 1 de recuperar: pide el codigo
    suspend fun solicitarRecuperacion(correo: String): ResultadoRecuperacion
    // Paso 2 de recuperar: cambia la contrasena con el codigo
    suspend fun restablecer(correo: String, codigo: String, nuevaPassword: String): String
    // Guarda los cambios del perfil en el backend
    suspend fun actualizarPerfil(nombre: String, rut: String, asignatura: Asignatura?, profesorGuia: String): Perfil
    // Cambia la contrasena del usuario conectado
    suspend fun cambiarPassword(actual: String, nueva: String): String
    /** Trae el perfil del servidor (ej: si un ADMIN le cambio el rol). */
    suspend fun refrescarPerfil()
    // Borra el token y los datos guardados
    suspend fun cerrarSesion()
}

// Version real: habla con el backend por Retrofit
class AuthRepositoryRemoto(
    private val api: TutorApi,
    private val preferencias: PreferenciasRepository
) : AuthRepository {

    override val perfil: Flow<Perfil> = preferencias.perfil

    override val servidor: Flow<String> = preferencias.servidor

    // La direccion se guarda en DataStore
    override suspend fun cambiarServidor(url: String) = preferencias.guardarServidor(url)

    // Llama a /salud para ver si el backend responde
    override suspend fun probarConexion() {
        llamarApi { api.salud() }
    }

    // Login: el backend devuelve el token y el usuario
    override suspend fun iniciarSesion(correo: String, password: String): Perfil =
        guardar(llamarApi { api.iniciarSesion(LoginRequest(correo.trim(), password)) })

    // Registro: el backend crea la cuenta y devuelve la sesion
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

    // El backend genera un codigo (en la demo lo devuelve)
    override suspend fun solicitarRecuperacion(correo: String): ResultadoRecuperacion {
        val r = llamarApi { api.recuperar(RecuperarRequest(correo.trim())) }
        return ResultadoRecuperacion(r.mensaje, r.codigoDemo)
    }

    // Envia el codigo y la nueva contrasena
    override suspend fun restablecer(correo: String, codigo: String, nuevaPassword: String): String =
        llamarApi { api.restablecer(RestablecerRequest(correo.trim(), codigo.trim(), nuevaPassword)) }.mensaje

    // Envia el perfil y guarda lo que responde el backend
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

    // Envia la contrasena actual y la nueva
    override suspend fun cambiarPassword(actual: String, nueva: String): String =
        llamarApi { api.cambiarPassword(CambiarPasswordRequest(actual, nueva)) }.mensaje

    // Vuelve a leer el perfil desde el backend
    override suspend fun refrescarPerfil() {
        val dto = llamarApi { api.miPerfil() }
        preferencias.guardarPerfil(dto.aPerfil(foto = preferencias.perfil.first().foto))
    }

    // Cerrar sesion solo borra los datos locales
    override suspend fun cerrarSesion() = preferencias.cerrarSesion()

    // Guarda el token y el perfil en DataStore
    private suspend fun guardar(sesion: SesionResponse): Perfil {
        val perfil = sesion.usuario.aPerfil(foto = preferencias.perfil.first().foto)
        preferencias.guardarSesion(sesion.token, perfil)
        return perfil
    }
}
