package cl.duoc.tutorvirtual.nativo

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import cl.duoc.tutorvirtual.data.repository.ArchivoNuevo
import java.io.File

/**
 * Archivos del material de los hitos y de los comentarios (recurso nativo: almacenamiento / selector de documentos).
 * Los archivos quedan en la carpeta privada de la app (filesDir/material).
 */
object GestorAdjuntos {

    /**
     * Lee el archivo que el docente eligio con el selector del sistema (Storage Access Framework).
     * No requiere permisos de almacenamiento: el sistema entrega acceso solo a ese archivo.
     */
    fun leer(context: Context, uri: Uri): ArchivoNuevo? = try {
        val resolver = context.contentResolver
        var nombre = "archivo"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) nombre = c.getString(0) ?: nombre
        }
        val mime = resolver.getType(uri)
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(nombre.substringAfterLast('.', "").lowercase())
            ?: "application/octet-stream"
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        ArchivoNuevo(nombre, mime, bytes)
    } catch (e: Exception) {
        null
    }

    /** Foto tomada con la camara (archivo en la carpeta privada de fotos). */
    fun leerFoto(ruta: String): ArchivoNuevo? = try {
        val archivo = File(ruta)
        ArchivoNuevo("foto_${System.currentTimeMillis()}.jpg", "image/jpeg", archivo.readBytes())
    } catch (e: Exception) {
        null
    }

    /**
     * Abre el archivo con otra app (ej: Word) SOLO EN MODO LECTURA:
     * se concede FLAG_GRANT_READ_URI_PERMISSION y nunca el permiso de escritura.
     * Devuelve false si no hay ninguna app capaz de abrirlo.
     */
    fun abrirConOtraApp(context: Context, archivo: File, mime: String): Boolean {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return try {
            context.startActivity(Intent.createChooser(intent, "Abrir (solo lectura) con").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
