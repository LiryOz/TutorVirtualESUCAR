package cl.duoc.tutorvirtual.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import cl.duoc.tutorvirtual.nativo.Notificador
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.rotate
import cl.duoc.tutorvirtual.ui.components.CampoPassword
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.ui.components.CampoValidado
import cl.duoc.tutorvirtual.ui.components.MensajeError
import cl.duoc.tutorvirtual.ui.components.SelectorFoto
import cl.duoc.tutorvirtual.viewmodel.PerfilViewModel

/**
 * Modificacion de perfil (se guarda en Spring Boot), cambio de contraseña,
 * foto y ajustes locales, y cierre de sesion.
 */
@Composable
fun PerfilScreen(
    irAUsuarios: () -> Unit,
    viewModel: PerfilViewModel = viewModel(factory = PerfilViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val ajustes by viewModel.ajustes.collectAsStateWithLifecycle()
    val foto by viewModel.foto.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Al activar recordatorios en Android 13+ se pide el permiso de notificaciones
    val pedirPermisoNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        viewModel.cambiarRecordatorios(concedido)
        if (!concedido) viewModel.avisar("Sin permiso de notificaciones no podemos recordarte los plazos")
    }
    // Al activar los recordatorios se pide el permiso de notificaciones
    fun alCambiarRecordatorios(activo: Boolean) {
        if (activo && !Notificador.tienePermiso(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pedirPermisoNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.cambiarRecordatorios(activo)
        }
    }
    val snackbar = remember { SnackbarHostState() }
    var verPassword by rememberSaveable { mutableStateOf(false) }
    var confirmarSalida by remember { mutableStateOf(false) }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            icon = { Icon(painterResource(R.drawable.ic_salir), contentDescription = null) },
            title = { Text("¿Cerrar sesión?") },
            text = { Text("Tus hitos y ajustes quedan guardados en este teléfono.") },
            confirmButton = { TextButton(onClick = { confirmarSalida = false; viewModel.cerrarSesion() }) { Text("Cerrar sesión") } },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar") } }
        )
    }

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let { snackbar.showSnackbar(it); viewModel.mensajeMostrado() }
    }

    Scaffold(contentWindowInsets = WindowInsets(0), snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        if (estado.cargando) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 700.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Rol Visita: solo puede mirar (no ve controles para modificar)
                val soloLectura = !estado.rol.puedeModificarDatos

                // ---------- Foto de perfil (camara / galeria) ----------
                if (!soloLectura) {
                    Card(Modifier.fillMaxWidth()) {
                        SelectorFoto(
                            ruta = foto,
                            alCambiar = viewModel::guardarFoto,
                            titulo = "Foto de perfil",
                            circular = true,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                // ---------- Datos personales (backend) ----------
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Mis datos", style = MaterialTheme.typography.titleLarge)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(painterResource(R.drawable.ic_correo), contentDescription = null)
                            Text(estado.correo, style = MaterialTheme.typography.bodyLarge)
                        }
                        // El rol lo asigna el servidor; aqui solo se muestra con sus privilegios
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("Rol: ${estado.rol.etiqueta}", style = MaterialTheme.typography.titleMedium)
                                Text(estado.rol.describirPrivilegios(), style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        if (soloLectura) {
                            Text(estado.nombre, style = MaterialTheme.typography.titleMedium)
                        } else {
                        CampoValidado(
                            valor = estado.nombre, alCambiar = viewModel::onNombreChange,
                            etiqueta = "Nombre completo *", error = estado.errores.nombre,
                            icono = R.drawable.ic_persona, maxCaracteres = 60
                        )
                        CampoValidado(
                            valor = estado.rut, alCambiar = viewModel::onRutChange,
                            etiqueta = "RUT *", error = estado.errores.rut,
                            icono = R.drawable.ic_pauta, ayuda = "Sin puntos, con guion: 12345678-5"
                        )

                        // Campos que solo aplican al estudiante (dependencia entre campos)
                        AnimatedVisibility(visible = estado.rol == Rol.Estudiante) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                CampoValidado(
                                    valor = estado.profesorGuia, alCambiar = viewModel::onProfesorGuiaChange,
                                    etiqueta = "Profesor guía *", error = estado.errores.profesorGuia,
                                    icono = R.drawable.ic_persona
                                )
                                Text("Asignatura *", style = MaterialTheme.typography.titleMedium)
                                GrupoRadio(
                                    opciones = Asignatura.entries,
                                    seleccionada = estado.asignatura,
                                    etiqueta = { it.etiqueta },
                                    alElegir = viewModel::onAsignaturaChange
                                )
                                MensajeError(estado.errores.asignatura)
                            }
                        }

                        Button(
                            onClick = viewModel::guardar,
                            enabled = !estado.guardando,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)
                        ) {
                            AnimatedContent(estado.guardando, label = "botonPerfil") { guardando ->
                                if (guardando) CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                                else Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(painterResource(R.drawable.ic_check), contentDescription = null)
                                    Text("Guardar perfil")
                                }
                            }
                        }
                        } // fin del formulario editable
                    }
                }

                // ---------- Cambiar contraseña (backend) ----------
                if (!soloLectura) Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.fillMaxWidth().toggleable(value = verPassword, onValueChange = { verPassword = it }, role = Role.Button),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(painterResource(R.drawable.ic_candado), contentDescription = null)
                            Text("Cambiar contraseña", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(start = 8.dp))
                            Icon(painterResource(R.drawable.ic_expandir), contentDescription = null,
                                modifier = Modifier.rotate(if (verPassword) 180f else 0f))
                        }
                        AnimatedVisibility(verPassword) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                CampoPassword(estado.passwordActual, viewModel::onPasswordActualChange, "Contraseña actual", estado.errorPasswordActual)
                                CampoPassword(estado.passwordNueva, viewModel::onPasswordNuevaChange, "Nueva contraseña", estado.errorPasswordNueva,
                                    ayuda = "Mínimo 8 caracteres, con letras y números")
                                CampoPassword(estado.passwordConfirmacion, viewModel::onPasswordConfirmacionChange, "Repetir nueva contraseña",
                                    estado.errorPasswordConfirmacion)
                                OutlinedButton(onClick = viewModel::cambiarPassword, enabled = !estado.cambiandoPassword, modifier = Modifier.fillMaxWidth()) {
                                    if (estado.cambiandoPassword) CircularProgressIndicator(Modifier.size(20.dp)) else Text("Actualizar contraseña")
                                }
                            }
                        }
                    }
                }

                // ---------- Administracion (solo ADMIN) ----------
                if (estado.rol.puedeAdministrarUsuarios) {
                    FilledTonalButton(onClick = irAUsuarios, modifier = Modifier.fillMaxWidth()) {
                        Icon(painterResource(R.drawable.ic_admin), contentDescription = null)
                        Text("Administrar usuarios y roles", Modifier.weight(1f).padding(start = 12.dp))
                    }
                }

                // ---------- Ajustes (DataStore) ----------
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Ajustes", style = MaterialTheme.typography.titleLarge)
                        FilaSwitch(
                            titulo = "Recordatorios de fechas límite",
                            detalle = "Aviso cuando un hito vence en 3 días o menos",
                            activo = ajustes.recordatorios,
                            alCambiar = ::alCambiarRecordatorios
                        )
                        HorizontalDivider()
                        FilaSwitch(
                            titulo = "Texto grande",
                            detalle = "Aumenta el tamaño de la letra en toda la app",
                            activo = ajustes.textoGrande,
                            alCambiar = viewModel::cambiarTextoGrande
                        )
                    }
                }

                OutlinedButton(onClick = { confirmarSalida = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(painterResource(R.drawable.ic_salir), contentDescription = null)
                    Text("Cerrar sesión", Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/** Grupo de RadioButton generico (sirve para Rol y Asignatura). */
@Composable
private fun <T> GrupoRadio(
    opciones: List<T>,
    seleccionada: T?,
    etiqueta: (T) -> String,
    alElegir: (T) -> Unit
) {
    Column(Modifier.selectableGroup()) {
        opciones.forEach { opcion ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = opcion == seleccionada, onClick = { alElegir(opcion) }, role = Role.RadioButton)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = opcion == seleccionada, onClick = null)
                Text(etiqueta(opcion), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** Fila con texto y Switch; toda la fila es tocable (mejor accesibilidad). */
@Composable
private fun FilaSwitch(titulo: String, detalle: String, activo: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = activo, onValueChange = alCambiar, role = Role.Switch)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(detalle, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(checked = activo, onCheckedChange = null)
    }
}
