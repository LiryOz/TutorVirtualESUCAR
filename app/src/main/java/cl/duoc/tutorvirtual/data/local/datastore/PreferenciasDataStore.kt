package cl.duoc.tutorvirtual.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

/**
 * Archivo DataStore "preferencias" (2.4.1): guarda datos simples clave-valor
 * de forma asincrona y persistente (reemplazo moderno de SharedPreferences).
 */
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

/** Nombres (claves) de cada dato guardado. */
object Claves {
    // Sesion: el token JWT que entrega Spring Boot (la contraseña NUNCA se guarda en el celular)
    val TOKEN = stringPreferencesKey("token")
    val USUARIO_ID = longPreferencesKey("usuario_id")
    // Direccion del backend en la red WiFi (ej: http://192.168.1.50:8080/)
    val SERVIDOR = stringPreferencesKey("servidor")
    // true cuando ya se dejaron los PDF de ejemplo en los hitos
    val MATERIAL_INICIAL = booleanPreferencesKey("material_inicial")
    val NOMBRE = stringPreferencesKey("nombre")
    val RUT = stringPreferencesKey("rut")
    val CORREO = stringPreferencesKey("correo")
    val ASIGNATURA = stringPreferencesKey("asignatura")
    val PROFESOR_GUIA = stringPreferencesKey("profesor_guia")
    val ROL = stringPreferencesKey("rol")
    val FOTO = stringPreferencesKey("foto")
    val RECORDATORIOS = booleanPreferencesKey("recordatorios")
    val TEXTO_GRANDE = booleanPreferencesKey("texto_grande")
}
