package cl.duoc.tutorvirtual.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import cl.duoc.tutorvirtual.ui.screens.CalendarioScreen
import cl.duoc.tutorvirtual.ui.screens.EventoFormScreen
import cl.duoc.tutorvirtual.ui.screens.FaqScreen
import cl.duoc.tutorvirtual.ui.screens.TareaDetalleScreen
import cl.duoc.tutorvirtual.ui.screens.TareaFormScreen
import cl.duoc.tutorvirtual.ui.screens.TareasScreen
import cl.duoc.tutorvirtual.ui.screens.UsuariosScreen
import cl.duoc.tutorvirtual.ui.screens.VisorDocumentoScreen
import java.time.LocalDate
import cl.duoc.tutorvirtual.ui.screens.GuiaDetalleScreen
import cl.duoc.tutorvirtual.ui.screens.GuiaScreen
import cl.duoc.tutorvirtual.ui.screens.HitoDetalleScreen
import cl.duoc.tutorvirtual.ui.screens.HitoFormScreen
import cl.duoc.tutorvirtual.ui.screens.HitosScreen
import cl.duoc.tutorvirtual.ui.screens.InicioScreen
import cl.duoc.tutorvirtual.ui.screens.PerfilScreen
import cl.duoc.tutorvirtual.ui.screens.SargentoScreen

/**
 * NavHost = el "escenario" donde se muestra la pantalla actual (2.2.3).
 * Cada composable(ruta) registra una pantalla.
 */
@Composable
fun AppNavHost(navController: NavHostController, miCorreo: String, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = Rutas.INICIO,
        modifier = modifier,
        // Transiciones entre pantallas (2.4.1): la nueva entra deslizándose y aparece suavemente
        enterTransition = { fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 8 } },
        exitTransition = { fadeOut(tween(200)) },
        popEnterTransition = { fadeIn(tween(300)) + slideInHorizontally(tween(300)) { -it / 8 } },
        popExitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(300)) { it / 8 } }
    ) {
        composable(Rutas.INICIO) {
            InicioScreen(
                irA = { ruta -> navController.navegarPrincipal(ruta) },
                abrirHito = { id -> navController.navigate(Rutas.hitoDetalle(id)) }
            )
        }
        composable(Rutas.GUIA) {
            GuiaScreen(abrirEtapa = { id -> navController.navigate(Rutas.guiaDetalle(id)) })
        }
        composable(
            Rutas.GUIA_DETALLE,
            arguments = listOf(navArgument("etapaId") { type = NavType.IntType })
        ) { entrada ->
            GuiaDetalleScreen(
                etapaId = entrada.arguments?.getInt("etapaId") ?: 1,
                // Al pasar a otra etapa reemplazamos la actual, así "volver" lleva a la lista
                irAEtapa = { id ->
                    navController.navigate(Rutas.guiaDetalle(id)) {
                        popUpTo(Rutas.GUIA)
                    }
                }
            )
        }
        // Pestaña "Sargento": chat con preguntas y respuestas del banco de dudas
        composable(Rutas.FAQ) {
            SargentoScreen(verBancoPreguntas = { navController.navigate(Rutas.FAQ_LISTA) })
        }
        composable(Rutas.FAQ_LISTA) { FaqScreen() }
        composable(Rutas.HITOS) {
            HitosScreen(
                nuevoHito = { navController.navigate(Rutas.hitoForm()) },
                editarHito = { id -> navController.navigate(Rutas.hitoForm(id)) },
                abrirHito = { id -> navController.navigate(Rutas.hitoDetalle(id)) }
            )
        }
        // Detalle del hito + conversación (comentarios con archivos)
        composable(Rutas.HITO_DETALLE, arguments = listOf(navArgument("hitoId") { type = NavType.LongType })) { e ->
            HitoDetalleScreen(
                hitoId = e.arguments?.getLong("hitoId") ?: 0L,
                editarHito = { id -> navController.navigate(Rutas.hitoForm(id)) },
                verDocumento = { ruta, tipo, mime -> navController.navigate(Rutas.visor(ruta, tipo, mime)) }
            )
        }
        composable(
            Rutas.HITO_FORM,
            arguments = listOf(navArgument("hitoId") {
                type = NavType.LongType
                defaultValue = -1L   // -1 significa "hito nuevo"
            })
        ) { entrada ->
            val id = entrada.arguments?.getLong("hitoId") ?: -1L
            HitoFormScreen(
                hitoId = id.takeIf { it > 0 },
                alTerminar = { navController.popBackStack() }
            )
        }
        composable(Rutas.PERFIL) { PerfilScreen(irAUsuarios = { navController.navigate(Rutas.USUARIOS) }) }
        composable(Rutas.USUARIOS) { UsuariosScreen(miCorreo = miCorreo) }

        // ---------- Tareas y material (backend) ----------
        composable(Rutas.TAREAS) {
            TareasScreen(
                abrirTarea = { navController.navigate(Rutas.tareaDetalle(it)) },
                nuevaTarea = { navController.navigate(Rutas.tareaForm()) }
            )
        }
        composable(Rutas.TAREA_DETALLE, arguments = listOf(navArgument("tareaId") { type = NavType.LongType })) { e ->
            TareaDetalleScreen(
                tareaId = e.arguments?.getLong("tareaId") ?: 0L,
                editarTarea = { navController.navigate(Rutas.tareaForm(it)) },
                verDocumento = { ruta, tipo, mime -> navController.navigate(Rutas.visor(ruta, tipo, mime)) },
                alEliminar = { navController.popBackStack() }
            )
        }
        composable(
            Rutas.TAREA_FORM,
            arguments = listOf(navArgument("tareaId") { type = NavType.LongType; defaultValue = -1L })
        ) { e ->
            val id = e.arguments?.getLong("tareaId")?.takeIf { it > 0 }
            TareaFormScreen(
                tareaId = id,
                alGuardar = { guardada ->
                    // Al crear, se pasa directo al detalle para adjuntar el material
                    navController.popBackStack()
                    if (id == null) navController.navigate(Rutas.tareaDetalle(guardada))
                },
                alCancelar = { navController.popBackStack() }
            )
        }
        composable(
            Rutas.VISOR,
            arguments = listOf(
                navArgument("ruta") { type = NavType.StringType },
                navArgument("tipo") { type = NavType.StringType },
                navArgument("mime") { type = NavType.StringType }
            )
        ) { e ->
            VisorDocumentoScreen(
                ruta = e.arguments?.getString("ruta").orEmpty(),
                tipo = TipoAdjunto.desdeCodigo(e.arguments?.getString("tipo")),
                mime = e.arguments?.getString("mime") ?: "application/pdf"
            )
        }

        // ---------- Calendario académico (backend + caché Room + API externa) ----------
        composable(Rutas.CALENDARIO) {
            CalendarioScreen(
                nuevaActividad = { fecha -> navController.navigate(Rutas.eventoForm(fecha = fecha)) },
                editarActividad = { id -> navController.navigate(Rutas.eventoForm(id = id)) }
            )
        }
        composable(
            Rutas.EVENTO_FORM,
            arguments = listOf(
                navArgument("eventoId") { type = NavType.LongType; defaultValue = -1L },
                navArgument("fecha") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { e ->
            EventoFormScreen(
                eventoId = e.arguments?.getLong("eventoId")?.takeIf { it > 0 },
                fechaSugerida = e.arguments?.getString("fecha")?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                alTerminar = { navController.popBackStack() }
            )
        }
    }
}

/**
 * Navega a un destino de la barra sin apilar pantallas repetidas:
 * vuelve al inicio de la pila y recuerda el estado de cada pestaña.
 */
fun NavHostController.navegarPrincipal(ruta: String) {
    navigate(ruta) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
