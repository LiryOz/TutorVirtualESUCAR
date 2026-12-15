package cl.duoc.tutorvirtual.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import cl.duoc.tutorvirtual.ui.components.FondoAnimado
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.duoc.tutorvirtual.BuildConfig
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.ui.components.BarraFortaleza
import cl.duoc.tutorvirtual.ui.components.CampoPassword
import cl.duoc.tutorvirtual.ui.components.CampoValidado
import cl.duoc.tutorvirtual.ui.components.LogoAnimado
import cl.duoc.tutorvirtual.ui.components.MensajeError
import cl.duoc.tutorvirtual.ui.theme.VerdeInstitucional
import cl.duoc.tutorvirtual.viewmodel.LoginViewModel
import cl.duoc.tutorvirtual.viewmodel.PasoRecuperacion
import cl.duoc.tutorvirtual.viewmodel.RecuperarViewModel
import cl.duoc.tutorvirtual.viewmodel.RegistroViewModel

private object RutasAuth {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val RECUPERAR = "recuperar"
}

/**
 * Navegación de las pantallas SIN sesión. Cuando el login o el registro guardan el token,
 * MainActivity detecta la sesión y muestra la app completa automáticamente.
 */
@Composable
fun AuthNavHost() {
    val nav = rememberNavController()
    NavHost(
        navController = nav,
        startDestination = RutasAuth.LOGIN,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        enterTransition = { fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 6 } },
        exitTransition = { fadeOut(tween(200)) },
        popEnterTransition = { fadeIn(tween(300)) },
        popExitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(300)) { it / 6 } }
    ) {
        composable(RutasAuth.LOGIN) {
            LoginScreen(
                irARegistro = { nav.navigate(RutasAuth.REGISTRO) },
                irARecuperar = { nav.navigate(RutasAuth.RECUPERAR) }
            )
        }
        composable(RutasAuth.REGISTRO) { RegistroScreen(volver = { nav.popBackStack() }) }
        composable(RutasAuth.RECUPERAR) { RecuperarScreen(volver = { nav.popBackStack() }) }
    }
}

/**
 * Contenedor común de las pantallas sin sesión:
 *  - Fondo verde con degradado y burbujas que flotan (FondoAnimado).
 *  - Encabezado blanco con el logo que "respira"; aparece creciendo.
 *  - Tarjeta blanca con el formulario que entra deslizándose desde abajo.
 *  - [errorParaSacudir]: cada vez que llega un error nuevo, la tarjeta se sacude.
 */
@Composable
private fun PantallaAuth(
    snackbar: SnackbarHostState,
    titulo: String,
    subtitulo: String,
    errorParaSacudir: String? = null,
    pie: String? = null,
    contenido: @Composable () -> Unit
) {
    val aparecer = remember { MutableTransitionState(false).apply { targetState = true } }

    // "Sacudida" horizontal de la tarjeta cuando algo sale mal (ej. contraseña incorrecta)
    val sacudida = remember { Animatable(0f) }
    LaunchedEffect(errorParaSacudir) {
        if (errorParaSacudir != null) {
            for (x in listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)) sacudida.animateTo(x, tween(45))
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, containerColor = Color.Transparent) { padding ->
        Box(Modifier.fillMaxSize()) {
            FondoAnimado()
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // ---------- Encabezado ----------
                AnimatedVisibility(
                    visibleState = aparecer,
                    enter = fadeIn(tween(600)) + scaleIn(tween(600, easing = FastOutSlowInEasing), initialScale = 0.7f)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LogoAnimado(tamano = 116.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(titulo, style = MaterialTheme.typography.headlineMedium, color = Color.White,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(subtitulo, style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
                    }
                }

                Spacer(Modifier.height(24.dp))

                // ---------- Tarjeta del formulario ----------
                AnimatedVisibility(
                    visibleState = aparecer,
                    enter = fadeIn(tween(600, delayMillis = 200)) +
                        slideInVertically(tween(700, delayMillis = 200, easing = FastOutSlowInEasing)) { it / 2 }
                ) {
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .widthIn(max = 480.dp)
                            .fillMaxWidth()
                            .graphicsLayer { translationX = sacudida.value.dp.toPx() }
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            contenido()
                        }
                    }
                }

                pie?.let {
                    Spacer(Modifier.height(20.dp))
                    Text(it, style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Título dentro de la tarjeta blanca. */
@Composable
private fun TituloTarjeta(texto: String, detalle: String? = null) {
    Text(texto, style = MaterialTheme.typography.titleLarge)
    detalle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp)) }
}

@Composable
private fun BotonPrincipal(texto: String, cargando: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !cargando,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(54.dp)
    ) {
        AnimatedContent(
            cargando,
            transitionSpec = { fadeIn(tween(200)) + scaleIn(initialScale = 0.8f) togetherWith fadeOut(tween(150)) },
            label = "boton_$texto"
        ) { c ->
            if (c) CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 3.dp)
            else Text(texto, style = MaterialTheme.typography.titleMedium)
        }
    }
}

// =====================================================================================
// LOGIN
// =====================================================================================

@Composable
fun LoginScreen(
    irARegistro: () -> Unit,
    irARecuperar: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(estado.error) {
        estado.error?.let { snackbar.showSnackbar(it); viewModel.errorMostrado() }
    }

    PantallaAuth(
        snackbar,
        titulo = "Tutor Virtual ESUCAR",
        subtitulo = "Tu guía para el Trabajo de Título",
        errorParaSacudir = estado.error,
        pie = "Escuela de Suboficiales de Carabineros de Chile"
    ) {
        TituloTarjeta("Iniciar sesión", "Revisa tus tareas, el calendario y tus hitos")
        CampoValidado(
            valor = estado.correo, alCambiar = viewModel::onCorreoChange,
            etiqueta = "Correo", error = estado.errorCorreo, icono = R.drawable.ic_correo,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        CampoPassword(
            valor = estado.password, alCambiar = viewModel::onPasswordChange,
            etiqueta = "Contraseña", error = estado.errorPassword
        )
        BotonPrincipal("Iniciar sesión", estado.cargando, viewModel::iniciarSesion)
        EsperandoServidor(estado.cargando)
        TextButton(onClick = irARecuperar, modifier = Modifier.fillMaxWidth()) { Text("¿Olvidaste tu contraseña?") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("¿No tienes cuenta?")
            TextButton(onClick = irARegistro) { Text("Regístrate") }
        }

        // Dirección del backend (IP del notebook en la misma red WiFi)
        TextButton(onClick = viewModel::abrirServidor, modifier = Modifier.fillMaxWidth()) {
            Text("Servidor: ${estado.servidor}  ·  Cambiar", style = MaterialTheme.typography.bodySmall)
        }

        // Solo en compilaciones de depuración: rellena el login con un usuario de prueba
        if (BuildConfig.DEBUG) {
            SelectorUsuarioPrueba { cuenta ->
                viewModel.onCorreoChange(cuenta.correo)
                viewModel.onPasswordChange(cuenta.password)
            }
        }
    }

    if (estado.editandoServidor) {
        AlertDialog(
            onDismissRequest = viewModel::cerrarServidor,
            title = { Text("Configurar servidor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Escribe la IP del notebook donde corre el backend. El celular y el notebook deben " +
                            "estar en la misma red WiFi. En el notebook la ves con el comando ipconfig.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    CampoValidado(
                        valor = estado.servidorEscrito, alCambiar = viewModel::onServidorChange,
                        etiqueta = "IP del notebook", error = estado.errorServidor,
                        ayuda = "Ej: 192.168.1.50  (puerto 8080 por defecto)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::guardarServidor, enabled = !estado.probandoServidor) {
                    if (estado.probandoServidor) CircularProgressIndicator(Modifier.size(20.dp))
                    else Text("Guardar y probar")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::cerrarServidor) { Text("Cerrar") } }
        )
    }
}

/**
 * Aviso mientras se espera la respuesta del backend al iniciar sesión.
 * El backend en Render (plan gratuito) se duerme tras 15 min sin uso y tarda cerca de un minuto en despertar:
 * a los 5 segundos se explica la espera para que el usuario no piense que la app se colgó.
 */
@Composable
private fun EsperandoServidor(esperando: Boolean) {
    var segundos by remember { mutableIntStateOf(0) }
    LaunchedEffect(esperando) {
        segundos = 0
        while (esperando) {
            delay(1_000)
            segundos++
        }
    }
    AnimatedVisibility(esperando, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Esperando respuesta del servidor…", style = MaterialTheme.typography.titleSmall)
                LinearProgressIndicator(Modifier.fillMaxWidth())
                AnimatedVisibility(segundos >= 5) {
                    Text(
                        "El servidor se está activando, puede tardar hasta un minuto la primera vez. " +
                            "No cierres la app (${segundos} s).",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

/** Usuarios de prueba que crea el backend al iniciar (ver README). */
private data class CuentaPrueba(val rol: String, val correo: String, val password: String)

private val cuentasPrueba = listOf(
    CuentaPrueba("Administrador", "admin@esucar.cl", "Admin2026"),
    CuentaPrueba("Profesor guía", "profesor@esucar.cl", "Profe2026"),
    CuentaPrueba("Estudiante (TT1)", "estudiante@esucar.cl", "Alumno2026"),
    CuentaPrueba("Visita (demo)", "visita@esucar.cl", "Visita2026")
)

/** Botón discreto que despliega los usuarios de prueba y rellena el formulario con el elegido. */
@Composable
private fun SelectorUsuarioPrueba(alElegir: (CuentaPrueba) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(onClick = { abierto = true }) {
            Text(
                "Usuario de prueba",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            cuentasPrueba.forEach { cuenta ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(cuenta.rol)
                            Text(cuenta.correo, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    onClick = { abierto = false; alElegir(cuenta) }
                )
            }
        }
    }
}

// =====================================================================================
// REGISTRO
// =====================================================================================

@Composable
fun RegistroScreen(
    volver: () -> Unit,
    viewModel: RegistroViewModel = viewModel(factory = RegistroViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(estado.error) {
        estado.error?.let { snackbar.showSnackbar(it); viewModel.errorMostrado() }
    }

    PantallaAuth(
        snackbar,
        titulo = "Crear cuenta",
        subtitulo = "Registro de estudiantes",
        errorParaSacudir = estado.error
    ) {
        TituloTarjeta("Tus datos", "Los docentes reciben su rol desde la Jefatura de Estudios.")
        CampoValidado(estado.nombre, viewModel::onNombreChange, "Nombre completo *", estado.errores.nombre,
            icono = R.drawable.ic_persona, maxCaracteres = 60)
        CampoValidado(estado.rut, viewModel::onRutChange, "RUT *", estado.errores.rut,
            icono = R.drawable.ic_pauta, ayuda = "Sin puntos, con guion: 12345678-5")
        CampoValidado(estado.correo, viewModel::onCorreoChange, "Correo *", estado.errores.correo,
            icono = R.drawable.ic_correo, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        CampoValidado(estado.profesorGuia, viewModel::onProfesorGuiaChange, "Profesor guía *", estado.errores.profesorGuia,
            icono = R.drawable.ic_persona)

        Text("Asignatura *", style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            Asignatura.entries.forEach { a ->
                Row(
                    Modifier.fillMaxWidth()
                        .selectable(selected = estado.asignatura == a, onClick = { viewModel.onAsignaturaChange(a) }, role = Role.RadioButton)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = estado.asignatura == a, onClick = null)
                    Text(a.etiqueta, Modifier.padding(start = 8.dp))
                }
            }
        }
        MensajeError(estado.errores.asignatura)

        CampoPassword(estado.password, viewModel::onPasswordChange, "Contraseña *", estado.errores.password,
            ayuda = "Mínimo 8 caracteres, con letras y números")
        AnimatedVisibility(estado.password.isNotEmpty()) { BarraFortaleza(estado.fortaleza, Modifier.padding(bottom = 8.dp)) }
        CampoPassword(estado.confirmacion, viewModel::onConfirmacionChange, "Repetir contraseña *", estado.errores.confirmacion)

        BotonPrincipal("Crear cuenta", estado.cargando, viewModel::registrar)
        TextButton(onClick = volver, modifier = Modifier.fillMaxWidth()) { Text("Ya tengo cuenta: iniciar sesión") }
    }
}

// =====================================================================================
// RECUPERAR CONTRASEÑA
// =====================================================================================

@Composable
fun RecuperarScreen(
    volver: () -> Unit,
    viewModel: RecuperarViewModel = viewModel(factory = RecuperarViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(estado.error) {
        estado.error?.let { snackbar.showSnackbar(it); viewModel.errorMostrado() }
    }

    PantallaAuth(
        snackbar,
        titulo = "Recuperar contraseña",
        subtitulo = "Te enviaremos un código de 6 dígitos",
        errorParaSacudir = estado.error
    ) {
        TituloTarjeta("Nueva contraseña", "Sigue los pasos para crear una nueva contraseña")

        // AnimatedContent: cada paso entra deslizándose
        AnimatedContent(
            targetState = estado.paso,
            transitionSpec = { (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut()) },
            label = "pasoRecuperacion"
        ) { paso ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when (paso) {
                    PasoRecuperacion.CORREO -> {
                        CampoValidado(estado.correo, viewModel::onCorreoChange, "Correo de tu cuenta", estado.errorCorreo,
                            icono = R.drawable.ic_correo, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                        BotonPrincipal("Enviar código", estado.cargando, viewModel::enviarCodigo)
                    }
                    PasoRecuperacion.CODIGO -> {
                        estado.info?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        // Modo demostración: el servidor no tiene correo configurado y entrega el código
                        estado.codigoDemo?.let { codigo ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                                Text(
                                    "Modo demostración — tu código es: $codigo",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        CampoValidado(estado.codigo, viewModel::onCodigoChange, "Código de 6 dígitos", estado.errorCodigo,
                            icono = R.drawable.ic_candado, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                        CampoPassword(estado.password, viewModel::onPasswordChange, "Nueva contraseña", estado.errorPassword,
                            ayuda = "Mínimo 8 caracteres, con letras y números")
                        CampoPassword(estado.confirmacion, viewModel::onConfirmacionChange, "Repetir nueva contraseña", estado.errorConfirmacion)
                        BotonPrincipal("Cambiar contraseña", estado.cargando, viewModel::restablecer)
                        TextButton(onClick = viewModel::volverAlCorreo, modifier = Modifier.fillMaxWidth()) { Text("Usar otro correo") }
                    }
                    PasoRecuperacion.LISTO -> {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.ic_ok), contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(72.dp))
                        }
                        Text(estado.info ?: "Contraseña actualizada", style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        BotonPrincipal("Volver a iniciar sesión", false, volver)
                    }
                }
            }
        }
        if (estado.paso != PasoRecuperacion.LISTO) {
            TextButton(onClick = volver, modifier = Modifier.fillMaxWidth()) { Text("Volver") }
        }
    }
}
