package cl.duoc.tutorvirtual

import android.app.Application
import android.content.Context
import cl.duoc.tutorvirtual.data.local.datastore.dataStore
import cl.duoc.tutorvirtual.data.local.room.AppDatabase
import cl.duoc.tutorvirtual.data.remote.ClienteHttp
import cl.duoc.tutorvirtual.data.remote.InterceptorBackend
import cl.duoc.tutorvirtual.data.repository.AuthRepository
import cl.duoc.tutorvirtual.data.repository.AuthRepositoryRemoto
import cl.duoc.tutorvirtual.data.repository.CalendarioRepository
import cl.duoc.tutorvirtual.data.repository.CalendarioRepositoryRemoto
import cl.duoc.tutorvirtual.data.repository.ComentarioRepository
import cl.duoc.tutorvirtual.data.repository.HitoRepository
import cl.duoc.tutorvirtual.data.repository.PreferenciasRepository
import cl.duoc.tutorvirtual.data.repository.MaterialRepository
import cl.duoc.tutorvirtual.data.repository.MaterialRepositoryLocal
import cl.duoc.tutorvirtual.data.repository.AvisoRepository
import cl.duoc.tutorvirtual.data.repository.AvisoRepositoryRemoto
import cl.duoc.tutorvirtual.data.repository.UsuariosRepository
import cl.duoc.tutorvirtual.data.repository.UsuariosRepositoryRemoto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

/**
 * Clase Application: existe una sola vez mientras la app esta abierta.
 * Guarda el "contenedor" con los repositorios para que todos los ViewModels
 * usen la misma base de datos y el mismo DataStore.
 */
class TutorApp : Application() {
    val contenedor: ContenedorApp by lazy { ContenedorApp(this) }

    // Se ejecuta al abrir la app (antes de cualquier pantalla)
    override fun onCreate() {
        super.onCreate()
        // La primera vez se dejan los PDF de Titulo I y II como material de ejemplo en los hitos
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val preferencias = contenedor.preferencias
            if (!preferencias.materialInicialCargado.first()) {
                val hitos = contenedor.hitoRepository.observarHitos().first()
                val listo = contenedor.materialRepository.cargarMaterialInicial(hitos)
                if (listo) preferencias.marcarMaterialInicialCargado()
            }
        }
    }
}

/**
 * Crea los repositorios una sola vez (inyeccion de dependencias manual y simple).
 *  - En el BACKEND (servidor): usuarios, calendario y avisos masivos.
 *  - En el CELULAR: hitos, material, comentarios, sesion y ajustes.
 */
class ContenedorApp(context: Context) {
    private val baseDatos by lazy { AppDatabase.obtener(context) }

    val preferencias: PreferenciasRepository by lazy { PreferenciasRepository(context.dataStore) }

    /**
     * Cliente del backend: agrega el token y cierra la sesion si responde 401.
     * Version publicada: siempre usa el servidor de Render (tutor.api.url en gradle.properties),
     * aunque el celular tenga guardada una IP de una instalacion anterior.
     */
    private val tutorApi by lazy {
        ClienteHttp.crearTutorApi(
            InterceptorBackend(
                obtenerServidor = { ClienteHttp.SERVIDOR_POR_DEFECTO },
                obtenerToken = { preferencias.token.first() },
                alExpirar = { preferencias.cerrarSesion() }
            )
        )
    }

    // ---------- Backend ----------
    val authRepository: AuthRepository by lazy { AuthRepositoryRemoto(tutorApi, preferencias) }

    val usuariosRepository: UsuariosRepository by lazy { UsuariosRepositoryRemoto(tutorApi) }

    val calendarioRepository: CalendarioRepository by lazy {
        CalendarioRepositoryRemoto(tutorApi, ClienteHttp.crearFeriadosApi(), baseDatos.eventoDao())
    }

    /** Avisos masivos que publican profesores y administradores (se leen del backend). */
    val avisoRepository: AvisoRepository by lazy { AvisoRepositoryRemoto(tutorApi) }

    // ---------- Solo en el celular ----------
    val hitoRepository: HitoRepository by lazy { HitoRepository(baseDatos.hitoDao()) }

    /** Conversacion de cada hito; los archivos van a la carpeta privada filesDir/comentarios. */
    val comentarioRepository: ComentarioRepository by lazy {
        ComentarioRepository(baseDatos.comentarioDao(), File(context.filesDir, "comentarios"))
    }

    /** Material del profesor en cada hito (PDF, Word o imagen). */
    val materialRepository: MaterialRepository by lazy {
        MaterialRepositoryLocal(
            dao = baseDatos.materialDao(),
            carpeta = File(context.filesDir, "material"),   // carpeta privada de la app
            abrirAsset = { ruta -> context.assets.open(ruta) }
        )
    }
}
