package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.UsuarioResumen
import cl.duoc.tutorvirtual.viewmodel.UsuariosViewModel

/** Solo ADMIN: ver usuarios, asignar roles y eliminar cuentas. */
@Composable
fun UsuariosScreen(
    miCorreo: String,
    viewModel: UsuariosViewModel = viewModel(factory = UsuariosViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var aEliminar by remember { mutableStateOf<UsuarioResumen?>(null) }
    LaunchedEffect(estado.mensaje) { estado.mensaje?.let { snackbar.showSnackbar(it); viewModel.mensajeMostrado() } }

    Scaffold(contentWindowInsets = WindowInsets(0), snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        if (estado.cargando) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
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
