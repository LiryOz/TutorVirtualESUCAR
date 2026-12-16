package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.UsuarioResumen
import cl.duoc.tutorvirtual.ui.components.BarraFortaleza
import cl.duoc.tutorvirtual.ui.components.CampoPassword
import cl.duoc.tutorvirtual.ui.components.CampoValidado
import cl.duoc.tutorvirtual.ui.components.MensajeError
import cl.duoc.tutorvirtual.viewmodel.NuevoUsuarioForm
import cl.duoc.tutorvirtual.viewmodel.UsuariosViewModel

/** Solo ADMIN: ver usuarios, crear cuentas (cualquier rol), asignar roles y eliminar cuentas. */
@Composable
fun UsuariosScreen(
    miCorreo: String,
    viewModel: UsuariosViewModel = viewModel(factory = UsuariosViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var aEliminar by remember { mutableStateOf<UsuarioResumen?>(null) }
    LaunchedEffect(estado.mensaje) { estado.mensaje?.let { snackbar.showSnackbar(it); viewModel.mensajeMostrado() } }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (!estado.cargando) {
                ExtendedFloatingActionButton(
                    onClick = viewModel::abrirNuevo,
                    icon = { Icon(painterResource(R.drawable.ic_agregar), contentDescription = null) },
                    text = { Text("Nuevo usuario") }
                )
            }
        }
    ) { padding ->
        if (estado.cargando) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            // Espacio abajo para que el boton flotante no tape la ultima fila
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(Modifier.widthIn(max = 700.dp).fillMaxWidth()) {
                    Text("Usuarios registrados: ${estado.usuarios.size}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        estado.conteoPorRol.entries.joinToString(" · ") { "${it.key.etiqueta}: ${it.value}" },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            items(estado.usuarios, key = { it.id }) { u ->
                FilaUsuario(u, esYo = u.correo.equals(miCorreo, ignoreCase = true),
                    alCambiarRol = { viewModel.cambiarRol(u, it) }, alEliminar = { aEliminar = u },
                    modifier = Modifier.widthIn(max = 700.dp).animateItem())
            }
        }
    }
    estado.nuevo?.let { form ->
        HojaNuevoUsuario(form, viewModel)
    }
    aEliminar?.let { u ->
        AlertDialog(
            onDismissRequest = { aEliminar = null },
            title = { Text("¿Eliminar cuenta?") },
            text = { Text("${u.nombre} (${u.correo}) ya no podrá iniciar sesión.") },
            confirmButton = { TextButton(onClick = { viewModel.eliminar(u); aEliminar = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { aEliminar = null }) { Text("Cancelar") } }
        )
    }
}

// Fila de un usuario con su rol y acciones
@Composable
private fun FilaUsuario(
    u: UsuarioResumen,
    esYo: Boolean,
    alCambiarRol: (Rol) -> Unit,
    alEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menu by remember { mutableStateOf(false) }
    Card(modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(u.nombre + if (esYo) " (tú)" else "", style = MaterialTheme.typography.titleSmall)
                Text(u.correo, style = MaterialTheme.typography.bodySmall)
            }
            Box {
                AssistChip(onClick = { if (!esYo) menu = true }, label = { Text(u.rol.etiqueta) }, enabled = !esYo)
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    Rol.todos.forEach { r ->
                        DropdownMenuItem(text = { Text(r.etiqueta) }, onClick = { menu = false; alCambiarRol(r) })
                    }
                }
            }
            if (!esYo) {
                IconButton(onClick = alEliminar) { Icon(painterResource(R.drawable.ic_eliminar), contentDescription = "Eliminar ${u.nombre}") }
            }
        }
    }
}

/** Formulario "Nuevo usuario" en una hoja inferior. Los campos cambian segun el rol elegido. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HojaNuevoUsuario(form: NuevoUsuarioForm, viewModel: UsuariosViewModel) {
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = viewModel::cerrarNuevo, sheetState = hoja) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Nuevo usuario", style = MaterialTheme.typography.titleLarge)
            Text(
                "La persona podrá iniciar sesión con este correo y contraseña.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("Rol *", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Rol.todos.forEach { r ->
                    FilterChip(
                        selected = form.rol == r,
                        onClick = { viewModel.onRolChange(r) },
                        label = { Text(r.etiqueta, maxLines = 1) }
                    )
                }
            }
            Text(form.rol.describirPrivilegios(), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)

            CampoValidado(form.nombre, viewModel::onNombreChange, "Nombre completo *", form.errores.nombre,
                icono = R.drawable.ic_persona, maxCaracteres = 60)
            CampoValidado(form.rut, viewModel::onRutChange, "RUT *", form.errores.rut,
                icono = R.drawable.ic_pauta, ayuda = "Sin puntos, con guion: 12345678-5")
            CampoValidado(form.correo, viewModel::onCorreoChange, "Correo *", form.errores.correo,
                icono = R.drawable.ic_correo, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            CampoPassword(form.password, viewModel::onPasswordChange, "Contraseña inicial *", form.errores.password,
                ayuda = "Mínimo 8 caracteres, con letras y números")
            AnimatedVisibility(form.password.isNotEmpty()) { BarraFortaleza(form.fortaleza, Modifier.padding(bottom = 8.dp)) }

            // Solo para estudiantes: aparece/desaparece animado al cambiar el rol
            AnimatedVisibility(form.pideDatosEstudiante) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CampoValidado(form.profesorGuia, viewModel::onProfesorGuiaChange, "Profesor guía *",
                        form.errores.profesorGuia, icono = R.drawable.ic_persona)
                    Text("Asignatura *", style = MaterialTheme.typography.titleSmall)
                    Column(Modifier.selectableGroup()) {
                        Asignatura.entries.forEach { a ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .selectable(selected = form.asignatura == a, onClick = { viewModel.onAsignaturaChange(a) },
                                        role = Role.RadioButton)
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = form.asignatura == a, onClick = null)
                                Text(a.etiqueta, Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                    MensajeError(form.errores.asignatura)
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = viewModel::cerrarNuevo, enabled = !form.guardando) { Text("Cancelar") }
                Button(onClick = viewModel::crearUsuario, enabled = !form.guardando) {
                    if (form.guardando) {
                        CircularProgressIndicator(Modifier.padding(end = 8.dp).size(18.dp), strokeWidth = 2.dp)
                    }
                    Text(if (form.guardando) "Creando..." else "Crear cuenta")
                }
            }
        }
    }
}
