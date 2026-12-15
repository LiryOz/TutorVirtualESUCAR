package cl.duoc.tutorvirtual.ui.navigation

import android.net.Uri
import androidx.annotation.DrawableRes
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import cl.duoc.tutorvirtual.ui.components.LogoSargento
import java.time.LocalDate

/**
 * Rutas (direcciones) de cada pantalla. El NavController navega usando estos textos
 * (2.2.3: "Rutas / Destinos").
 */
object Rutas {
    const val INICIO = "inicio"
    const val GUIA = "guia"
    const val GUIA_DETALLE = "guia/{etapaId}"
    const val FAQ = "faq"                  // chat con el Sargento
    const val FAQ_LISTA = "faq/lista"      // banco de preguntas con buscador
    const val HITOS = "hitos"
    const val HITO_FORM = "hito_form?hitoId={hitoId}"
    const val HITO_DETALLE = "hito/{hitoId}"     // detalle + conversación
    const val PERFIL = "perfil"
    const val TAREAS = "tareas"
    const val TAREA_DETALLE = "tarea/{tareaId}"
    const val TAREA_FORM = "tarea_form?tareaId={tareaId}"
    const val CALENDARIO = "calendario"
    const val EVENTO_FORM = "evento_form?eventoId={eventoId}&fecha={fecha}"
    const val VISOR = "visor?ruta={ruta}&tipo={tipo}&mime={mime}"
    const val USUARIOS = "usuarios"

    fun guiaDetalle(etapaId: Int) = "guia/$etapaId"

    /** Detalle del hito con su conversación (comentarios). */
    fun hitoDetalle(hitoId: Long) = "hito/$hitoId"

    /** Sin id = crear un hito nuevo; con id = editar uno existente. */
    fun hitoForm(hitoId: Long? = null) =
        if (hitoId == null) "hito_form" else "hito_form?hitoId=$hitoId"

    fun tareaDetalle(id: Long) = "tarea/$id"
    fun tareaForm(id: Long? = null) = if (id == null) "tarea_form" else "tarea_form?tareaId=$id"

    fun eventoForm(id: Long? = null, fecha: LocalDate? = null): String {
        val partes = listOfNotNull(id?.let { "eventoId=$it" }, fecha?.let { "fecha=$it" })
        return if (partes.isEmpty()) "evento_form" else "evento_form?" + partes.joinToString("&")
    }

    /** La ruta del archivo se codifica porque contiene "/" */
    fun visor(ruta: String, tipo: TipoAdjunto, mime: String) =
        "visor?ruta=${Uri.encode(ruta)}&tipo=${tipo.name}&mime=${Uri.encode(mime)}"
}

/**
 * Los 5 destinos de primer nivel que aparecen en la barra de navegación.
 * [esImagen] = true: el ícono es una imagen a color (el Sargento) y no se tiñe.
 */
enum class DestinoPrincipal(
    val ruta: String,
    val etiqueta: String,
    @DrawableRes val icono: Int,
    val esImagen: Boolean = false
) {
    INICIO(Rutas.INICIO, "Inicio", R.drawable.ic_home),
    TAREAS(Rutas.TAREAS, "Tareas", R.drawable.ic_tarea),
    CALENDARIO(Rutas.CALENDARIO, "Calendario", R.drawable.ic_calendario),
    // Asistente para todos los roles (estudiante, profesor, administrador y visita)
    FAQ(Rutas.FAQ, "Sargento", LogoSargento, esImagen = true),
    HITOS(Rutas.HITOS, "Hitos", R.drawable.ic_hito)
    // "Perfil", "Usuarios y roles" y "Cerrar sesión" están en el botón de la cuenta
    // (esquina superior derecha), así la barra inferior queda más simple.
}

/** Título que se muestra en la TopAppBar según la ruta actual. */
fun tituloDeRuta(ruta: String?): String = when (ruta) {
    Rutas.GUIA -> "Guía metodológica"
    Rutas.GUIA_DETALLE -> "Etapa de la guía"
    Rutas.FAQ -> "Sargento · Asistente virtual"
    Rutas.FAQ_LISTA -> "Banco de preguntas"
    Rutas.HITOS -> "Mis hitos"
    Rutas.HITO_FORM -> "Hito"
    Rutas.HITO_DETALLE -> "Detalle del hito"
    Rutas.PERFIL -> "Mi perfil"
    Rutas.TAREAS -> "Tareas y material"
    Rutas.TAREA_DETALLE -> "Tarea"
    Rutas.TAREA_FORM -> "Tarea"
    Rutas.CALENDARIO -> "Calendario académico 2026"
    Rutas.EVENTO_FORM -> "Actividad"
    Rutas.VISOR -> "Material"
    Rutas.USUARIOS -> "Usuarios y roles"
    else -> "Tutor Virtual ESUCAR"
}

/** Pestaña de la barra que se marca para cada sub-pantalla. */
fun destinoPadre(ruta: String?): DestinoPrincipal? = when (ruta) {
    Rutas.GUIA, Rutas.GUIA_DETALLE -> DestinoPrincipal.INICIO
    Rutas.FAQ_LISTA -> DestinoPrincipal.FAQ
    Rutas.HITO_FORM, Rutas.HITO_DETALLE -> DestinoPrincipal.HITOS
    Rutas.TAREA_DETALLE, Rutas.TAREA_FORM, Rutas.VISOR -> DestinoPrincipal.TAREAS
    Rutas.EVENTO_FORM -> DestinoPrincipal.CALENDARIO
    Rutas.PERFIL, Rutas.USUARIOS -> null   // se abren desde el menú de la cuenta
    else -> DestinoPrincipal.entries.firstOrNull { it.ruta == ruta }
}
