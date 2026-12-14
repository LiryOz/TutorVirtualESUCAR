package cl.duoc.tutorvirtual.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.ui.components.BarraFortaleza
import cl.duoc.tutorvirtual.ui.components.CampoPassword
import cl.duoc.tutorvirtual.ui.components.CampoValidado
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

/** Contenedor común: centrado, con scroll y ancho máximo para tablets. */
@Composable
private fun PantallaAuth(
    snackbar: SnackbarHostState,
    contenido: @Composable () -> Unit
) {
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(Modifier.widthIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                contenido()
            }
        }
    }
}

@Composable
private fun Encabezado(titulo: String, subtitulo: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painterResource(R.mipmap.ic_launcher_foreground),
            contentDescription = "Logo Tutor Virtual ESUCAR",
            modifier = Modifier.size(110.dp).clip(CircleShape).background(VerdeInstitucional)
        )
        Text(titulo, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(subtitulo, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 12.dp))
    }
}

@Composable
private fun BotonPrincipal(texto: String, cargando: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !cargando, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        AnimatedContent(cargando, label = "boton_$texto") { c ->
            if (c) CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 3.dp)
            else Text(texto)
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

    PantallaAuth(snackbar) {
        Encabezado("Tutor Virtual ESUCAR", "Inicia sesión para ver tus tareas, el calendario y tus hitos")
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
        TextButton(onClick = irARecuperar, modifier = Modifier.fillMaxWidth()) { Text("¿Olvidaste tu contraseña?") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("¿No tienes cuenta?")
            TextButton(onClick = irARegistro) { Text("Regístrate") }
        }

        // Dirección del backend (IP del notebook en la misma red WiFi)
        TextButton(onClick = viewModel::abrirServidor, modifier = Modifier.fillMaxWidth()) {
            Text("Servidor: ${estado.servidor}  ·  Cambiar", style = MaterialTheme.typography.bodySmall)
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

    PantallaAuth(snackbar) {
        Encabezado("Crear cuenta", "Registro de estudiantes. Los docentes reciben su rol desde la Jefatura de Estudios.")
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

    PantallaAuth(snackbar) {
        Encabezado("Recuperar contraseña", "Te enviaremos un código de 6 dígitos para crear una nueva contraseña")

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
