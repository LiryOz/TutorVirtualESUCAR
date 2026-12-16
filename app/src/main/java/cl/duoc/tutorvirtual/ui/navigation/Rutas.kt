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
    const val HITO_DETALLE = "hito/{hitoId}"     // detalle + conversacion
    const val PERFIL = "perfil"
    const val CALENDARIO = "calendario"
    const val EVENTO_FORM = "evento_form?eventoId={eventoId}&fecha={fecha}"
    const val VISOR = "visor?ruta={ruta}&tipo={tipo}&mime={mime}"
    const val USUARIOS = "usuarios"

    // Ruta del detalle de una etapa de la guia
    fun guiaDetalle(etapaId: Int) = "guia/$etapaId"

    /** Detalle del hito con su conversacion (comentarios). */
    fun hitoDetalle(hitoId: Long) = "hito/$hitoId"

    /** Sin id = crear un hito nuevo; con id = editar uno existente. */
    fun hitoForm(hitoId: Long? = null) =
        if (hitoId == null) "hito_form" else "hito_form?hitoId=$hitoId"

    // Ruta del formulario de actividad (con id o fecha opcional)
    fun eventoForm(id: Long? = null, fecha: LocalDate? = null): String {
        val partes = listOfNotNull(id?.let { "eventoId=$it" }, fecha?.let { "fecha=$it" })
        return if (partes.isEmpty()) "evento_form" else "evento_form?" + partes.joinToString("&")
    }

    /** La ruta del archivo se codifica porque contiene "/" */
    fun visor(ruta: String, tipo: TipoAdjunto, mime: String) =
        "visor?ruta=${Uri.encode(ruta)}&tipo=${tipo.name}&mime=${Uri.encode(mime)}"
}

/**
 * Los 4 destinos de primer nivel que aparecen en la barra de navegacion.
 * [esImagen] = true: el icono es una imagen a color (el Sargento) y no se tiñe.
 */
enum class DestinoPrincipal(
    val ruta: String,
    val etiqueta: String,
    @DrawableRes val icono: Int,
    val esImagen: Boolean = false
) {
    INICIO(Rutas.INICIO, "Inicio", R.drawable.ic_home),
    // Los hitos traen el material del profesor y la conversacion
    HITOS(Rutas.HITOS, "Hitos", R.drawable.ic_hito),
    CALENDARIO(Rutas.CALENDARIO, "Calendario", R.drawable.ic_calendario),
    // Asistente para todos los roles (estudiante, profesor, administrador y visita)
    FAQ(Rutas.FAQ, "Sargento", LogoSargento, esImagen = true)
    // "Perfil", "Usuarios y roles" y "Cerrar sesion" estan en el boton de la cuenta
    // (esquina superior derecha), asi la barra inferior queda mas simple.
}

/** Titulo que se muestra en la TopAppBar segun la ruta actual. */
fun tituloDeRuta(ruta: String?): String = when (ruta) {
    Rutas.GUIA -> "Guía metodológica"
    Rutas.GUIA_DETALLE -> "Etapa de la guía"
    Rutas.FAQ -> "Sargento · Asistente virtual"
    Rutas.FAQ_LISTA -> "Banco de preguntas"
    Rutas.HITOS -> "Mis hitos"
    Rutas.HITO_FORM -> "Hito"
    Rutas.HITO_DETALLE -> "Detalle del hito"
    Rutas.PERFIL -> "Mi perfil"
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
    Rutas.HITO_FORM, Rutas.HITO_DETALLE, Rutas.VISOR -> DestinoPrincipal.HITOS
    Rutas.EVENTO_FORM -> DestinoPrincipal.CALENDARIO
    Rutas.PERFIL, Rutas.USUARIOS -> null   // se abren desde el menu de la cuenta
    else -> DestinoPrincipal.entries.firstOrNull { it.ruta == ruta }
}
