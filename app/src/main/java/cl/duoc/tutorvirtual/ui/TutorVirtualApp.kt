package cl.duoc.tutorvirtual.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import java.io.File
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.ui.navigation.Rutas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import cl.duoc.tutorvirtual.ui.components.AvatarSargento
import androidx.compose.ui.graphics.Color
import cl.duoc.tutorvirtual.ui.theme.VerdeAcento
import cl.duoc.tutorvirtual.ui.theme.VerdeInstitucional
import cl.duoc.tutorvirtual.ui.theme.VerdeSecundario
import androidx.compose.ui.res.painterResource
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.ui.components.RevisarRecordatoriosAlIniciar
import cl.duoc.tutorvirtual.ui.navigation.AppNavHost
import cl.duoc.tutorvirtual.ui.navigation.DestinoPrincipal
import cl.duoc.tutorvirtual.ui.navigation.destinoPadre
import cl.duoc.tutorvirtual.ui.navigation.navegarPrincipal
import cl.duoc.tutorvirtual.ui.navigation.tituloDeRuta

/**
 * Estructura general de la app: TopAppBar + navegación + contenido.
 * Diseño adaptable (2.2.1 Window Size Classes):
 *  - Teléfono (Compact): barra inferior NavigationBar.
 *  - Tablet (Medium/Expanded): barra lateral NavigationRail.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorVirtualApp(anchoVentana: WindowWidthSizeClass, perfil: Perfil, cerrarSesion: () -> Unit) {
    val miCorreo = perfil.correo
    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    // ¿La pantalla actual es una de las 5 principales? Si no, mostramos "volver".
    val esPrincipal = DestinoPrincipal.entries.any { it.ruta == rutaActual }
    val usarRail = anchoVentana != WindowWidthSizeClass.Compact

    // Al abrir la app: aviso de hitos próximos a vencer (notificación local)
    RevisarRecordatoriosAlIniciar()

    // Qué ítem de la barra se marca: las sub-pantallas marcan a su "padre"
    fun estaSeleccionado(destino: DestinoPrincipal) = destinoPadre(rutaActual) == destino

    // Colores de los ítems de la barra: íconos y letras blancas sobre el verde;
    // la pestaña elegida se marca con el verde acento.
    val coloresBarra = NavigationBarItemDefaults.colors(
        selectedIconColor = VerdeSecundario,
        selectedTextColor = Color.White,
        indicatorColor = VerdeAcento,
        unselectedIconColor = Color.White,
        unselectedTextColor = Color.White
    )
    val coloresRail = NavigationRailItemDefaults.colors(
        selectedIconColor = VerdeSecundario,
        selectedTextColor = Color.White,
        indicatorColor = VerdeAcento,
        unselectedIconColor = Color.White,
        unselectedTextColor = Color.White
    )

    Row(Modifier.fillMaxSize()) {
        if (usarRail) {
            NavigationRail(containerColor = VerdeInstitucional) {
                DestinoPrincipal.entries.forEach { destino ->
                    NavigationRailItem(
                        selected = estaSeleccionado(destino),
                        onClick = { navController.navegarPrincipal(destino.ruta) },
                        icon = { IconoDestino(destino, estaSeleccionado(destino)) },
                        label = { Text(destino.etiqueta, maxLines = 1) },
                        colors = coloresRail
                    )
                }
            }
        }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(tituloDeRuta(rutaActual)) },
                    navigationIcon = {
                        if (!esPrincipal) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(painterResource(R.drawable.ic_volver), contentDescription = "Volver")
                            }
                        }
                    },
                    // Esquina superior derecha: cuenta del usuario (como en otras apps)
                    actions = {
                        MenuUsuario(
                            perfil = perfil,
                            irA = { ruta -> navController.navigate(ruta) { launchSingleTop = true } },
                            cerrarSesion = cerrarSesion
                        )
                    },
                    // Barra superior verde con el título y la flecha "volver" en blanco
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = VerdeInstitucional,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                if (!usarRail) {
                    NavigationBar(containerColor = VerdeInstitucional) {
                        DestinoPrincipal.entries.forEach { destino ->
                            NavigationBarItem(
                                selected = estaSeleccionado(destino),
                                onClick = { navController.navegarPrincipal(destino.ruta) },
                                icon = { IconoDestino(destino, estaSeleccionado(destino)) },
                                label = { Text(destino.etiqueta, maxLines = 1) },
                                colors = coloresBarra
                            )
                        }
                    }
                }
            }
        ) { padding ->
            // consumeWindowInsets: así el teclado no suma el alto de la barra inferior (chat del Sargento)
            AppNavHost(navController, miCorreo, Modifier.padding(padding).consumeWindowInsets(padding))
        }
    }
}

/**
 * Botón de la cuenta (esquina superior derecha): círculo con la inicial del usuario.
 * Al tocarlo despliega quién inició sesión, "Mi perfil", "Usuarios y roles" (solo
 * administrador) y "Cerrar sesión" (con confirmación).
 */
@Composable
private fun MenuUsuario(perfil: Perfil, irA: (String) -> Unit, cerrarSesion: () -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    var confirmarSalida by remember { mutableStateOf(false) }
    val inicial = perfil.nombre.trim().firstOrNull()?.uppercaseChar()
        ?: perfil.correo.firstOrNull()?.uppercaseChar() ?: '?'

    Box {
        IconButton(onClick = { abierto = true }) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(Color.White)
                    .border(2.dp, VerdeAcento, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Inicial de respaldo; si hay foto de perfil, Coil la carga encima
                Text(inicial.toString(), color = VerdeInstitucional, fontWeight = FontWeight.Bold)
                perfil.foto?.let { ruta ->
                    AsyncImage(
                        model = File(ruta),
                        contentDescription = "Mi cuenta",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize().clip(CircleShape)
                    )
                }
            }
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            // Encabezado: quién está conectado
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(perfil.nombre.ifBlank { "Mi cuenta" }, style = MaterialTheme.typography.titleMedium)
                Text(perfil.correo, style = MaterialTheme.typography.bodySmall)
                Text(perfil.rol.etiqueta, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Mi perfil y ajustes") },
                leadingIcon = { Icon(painterResource(R.drawable.ic_persona), contentDescription = null) },
                onClick = { abierto = false; irA(Rutas.PERFIL) }
            )
            if (perfil.rol.puedeAdministrarUsuarios) {
                DropdownMenuItem(
                    text = { Text("Usuarios y roles") },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_admin), contentDescription = null) },
                    onClick = { abierto = false; irA(Rutas.USUARIOS) }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Cerrar sesión", color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_salir), contentDescription = null,
                    tint = MaterialTheme.colorScheme.error) },
                onClick = { abierto = false; confirmarSalida = true }
            )
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            icon = { Icon(painterResource(R.drawable.ic_salir), contentDescription = null) },
            title = { Text("¿Cerrar sesión?") },
            text = { Text("Tendrás que volver a ingresar tu correo y contraseña.") },
            confirmButton = { TextButton(onClick = { confirmarSalida = false; cerrarSesion() }) { Text("Cerrar sesión") } },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar") } }
        )
    }
}

/**
 * Ícono de cada pestaña. El Sargento es una imagen a color (no se tiñe de blanco);
 * al seleccionarlo crece un poco con un pequeño rebote.
 */
@Composable
private fun IconoDestino(destino: DestinoPrincipal, seleccionado: Boolean) {
    if (destino.esImagen) {
        val escala by animateFloatAsState(
            if (seleccionado) 1.15f else 1f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "escalaSargento"
        )
        AvatarSargento(26.dp, Modifier.scale(escala), borde = Color.White)
    } else {
        Icon(painterResource(destino.icono), contentDescription = null)
    }
}
