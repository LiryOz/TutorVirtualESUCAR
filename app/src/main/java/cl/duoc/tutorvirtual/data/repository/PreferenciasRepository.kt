package cl.duoc.tutorvirtual.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import cl.duoc.tutorvirtual.data.local.datastore.Claves
import cl.duoc.tutorvirtual.data.model.Ajustes
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.remote.ClienteHttp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * DataStore (2.4.1): sesión (token JWT + copia del perfil), dirección del servidor, foto y ajustes.
 * El perfil "oficial" vive en el backend; aquí se guarda una copia para usar la app sin red.
 */
class PreferenciasRepository(private val dataStore: DataStore<Preferences>) {

    val token: Flow<String?> = dataStore.data.map { it[Claves.TOKEN] }.distinctUntilChanged()

    /** Dirección del backend. Si nunca se configuró, se usa la de gradle.properties. */
    val servidor: Flow<String> = dataStore.data
        .map { it[Claves.SERVIDOR] ?: ClienteHttp.SERVIDOR_POR_DEFECTO }
        .distinctUntilChanged()

    val tareasInicialesCargadas: Flow<Boolean> = dataStore.data.map { it[Claves.TAREAS_INICIALES] ?: false }

    val perfil: Flow<Perfil> = dataStore.data.map { p ->
        Perfil(
            id = p[Claves.USUARIO_ID] ?: 0L,
            nombre = p[Claves.NOMBRE] ?: "",
            rut = p[Claves.RUT] ?: "",
            correo = p[Claves.CORREO] ?: "",
            asignatura = Asignatura.desdeCodigo(p[Claves.ASIGNATURA]),
            profesorGuia = p[Claves.PROFESOR_GUIA] ?: "",
            rol = Rol.desdeCodigo(p[Claves.ROL]),
            foto = p[Claves.FOTO]
        )
    }.distinctUntilChanged()

    val ajustes: Flow<Ajustes> = dataStore.data.map { p ->
        Ajustes(
            recordatorios = p[Claves.RECORDATORIOS] ?: true,
            textoGrande = p[Claves.TEXTO_GRANDE] ?: false
        )
    }.distinctUntilChanged()

    val esProfesor: Flow<Boolean> = perfil.map { it.rol.puedeAprobarHitos }

    /** Guarda el token y los datos del usuario después de iniciar sesión o registrarse. */
    suspend fun guardarSesion(token: String, perfil: Perfil) {
        dataStore.edit { p ->
            p[Claves.TOKEN] = token
            escribirPerfil(p, perfil)
        }
    }

    /** Actualiza la copia local del perfil (el token no cambia). */
    suspend fun guardarPerfil(perfil: Perfil) {
        dataStore.edit { p -> escribirPerfil(p, perfil) }
    }

    /** Borra el token y los datos personales. Los ajustes de la app se conservan. */
    suspend fun cerrarSesion() {
        dataStore.edit { p ->
            listOf(Claves.TOKEN, Claves.NOMBRE, Claves.RUT, Claves.CORREO, Claves.ASIGNATURA,
                Claves.PROFESOR_GUIA, Claves.ROL).forEach { p.remove(it) }
            p.remove(Claves.USUARIO_ID)
        }
    }

    suspend fun guardarServidor(url: String) {
        dataStore.edit { it[Claves.SERVIDOR] = url }
    }

    suspend fun marcarTareasInicialesCargadas() {
        dataStore.edit { it[Claves.TAREAS_INICIALES] = true }
    }

    suspend fun guardarFoto(ruta: String?) {
        dataStore.edit { p -> if (ruta == null) p.remove(Claves.FOTO) else p[Claves.FOTO] = ruta }
    }

    suspend fun cambiarRecordatorios(activo: Boolean) {
        dataStore.edit { it[Claves.RECORDATORIOS] = activo }
    }

    suspend fun cambiarTextoGrande(activo: Boolean) {
        dataStore.edit { it[Claves.TEXTO_GRANDE] = activo }
    }

    private fun escribirPerfil(p: androidx.datastore.preferences.core.MutablePreferences, perfil: Perfil) {
        p[Claves.USUARIO_ID] = perfil.id
        p[Claves.NOMBRE] = perfil.nombre
        p[Claves.RUT] = perfil.rut
        p[Claves.CORREO] = perfil.correo
        if (perfil.asignatura != null) p[Claves.ASIGNATURA] = perfil.asignatura.name else p.remove(Claves.ASIGNATURA)
        p[Claves.PROFESOR_GUIA] = perfil.profesorGuia
        p[Claves.ROL] = perfil.rol.codigo
    }
}
