package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.Aviso
import cl.duoc.tutorvirtual.ui.components.CampoValidado
import cl.duoc.tutorvirtual.validation.AvisoValidator
import cl.duoc.tutorvirtual.viewmodel.AvisosUiState
import cl.duoc.tutorvirtual.viewmodel.AvisosViewModel
import java.time.format.DateTimeFormatter

// Formato corto de la fecha del aviso: "16-12 10:15"
private val formatoAviso: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM HH:mm")

/**
 * Tarjeta de avisos masivos en el inicio.
 *  - Estudiante: ve los avisos de sus profesores (si no hay ninguno, la tarjeta no aparece).
 *  - Profesor guia y administrador: ademas tienen el boton "Nuevo aviso".
 * [avisar] muestra un mensaje corto abajo de la pantalla (snackbar).
 */
@Composable
fun SeccionAvisos(
    avisar: (String) -> Unit,
    viewModel: AvisosViewModel = viewModel(factory = AvisosViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var aEliminar by remember { mutableStateOf<Aviso?>(null) }

    // Cuando el ViewModel deja un mensaje, se muestra y se limpia
    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let { avisar(it); viewModel.mensajeMostrado() }
    }

    // El estudiante sin avisos no ve la tarjeta (para no ocupar espacio)
    val mostrar = estado.avisos.isNotEmpty() || estado.puedePublicar
    if (mostrar) {
        TarjetaAvisos(
            estado = estado,
            alNuevo = viewModel::abrirFormulario,
            alRecargar = viewModel::recargar,
            alEliminar = { aEliminar = it }
        )
    }

    // Dialogo para escribir un aviso nuevo
    if (estado.formulario.abierto) {
        DialogoNuevoAviso(
            estado = estado,
            alTitulo = viewModel::onTituloChange,
            alMensaje = viewModel::onMensajeChange,
            alPublicar = viewModel::publicar,
            alCerrar = viewModel::cerrarFormulario
        )
    }

    // Confirmacion antes de borrar
    aEliminar?.let { a ->
        AlertDialog(
            onDismissRequest = { aEliminar = null },
            icon = { Icon(painterResource(R.drawable.ic_eliminar), contentDescription = null) },
            title = { Text("¿Eliminar aviso?") },
            text = { Text("Los estudiantes dejarán de ver \"${a.titulo}\".") },
            confirmButton = { TextButton(onClick = { viewModel.eliminar(a); aEliminar = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { aEliminar = null }) { Text("Cancelar") } }
        )
    }
}

// Tarjeta con la lista de avisos y el boton Nuevo aviso
@Composable
private fun TarjetaAvisos(
    estado: AvisosUiState,
    alNuevo: () -> Unit,
    alRecargar: () -> Unit,
    alEliminar: (Aviso) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Titulo de la tarjeta + boton para publicar (solo docentes)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(R.drawable.ic_notificacion), contentDescription = null)
                Text(
                    if (estado.puedePublicar) "Avisos para estudiantes" else "Avisos de tus profesores",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (estado.cargando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
            if (estado.puedePublicar) {
                FilledTonalButton(onClick = alNuevo) {
                    Icon(painterResource(R.drawable.ic_agregar), contentDescription = null, Modifier.size(18.dp))
                    Text("Nuevo aviso", Modifier.padding(start = 8.dp))
                }
            }

            // Mensajes cuando la lista esta vacia
            if (estado.avisos.isEmpty() && !estado.cargando) {
                Text(
                    if (estado.sinConexion) "No se pudieron cargar los avisos (sin conexión)."
                    else "Aún no hay avisos. Lo que publiques aparecerá al inicio de cada estudiante.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (estado.sinConexion) {
                TextButton(onClick = alRecargar) { Text("Reintentar") }
            }

            // Un bloque por aviso, separados por una linea
            estado.avisos.forEachIndexed { i, aviso ->
                if (i > 0) HorizontalDivider()
                FilaAviso(aviso, estado.puedeBorrar(aviso)) { alEliminar(aviso) }
            }
        }
    }
}

// Un aviso: titulo, mensaje, autor y fecha
@Composable
private fun FilaAviso(aviso: Aviso, puedeBorrar: Boolean, alEliminar: () -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(aviso.titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(aviso.mensaje, style = MaterialTheme.typography.bodyMedium)
            // Quien lo publico y cuando
            val fecha = aviso.fecha?.format(formatoAviso)?.let { " · $it" }.orEmpty()
            Text(
                "${aviso.autorNombre} · ${aviso.autorRol.etiqueta}$fecha",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f)
            )
        }
        if (puedeBorrar) {
            IconButton(onClick = alEliminar) {
                Icon(painterResource(R.drawable.ic_eliminar), contentDescription = "Eliminar aviso ${aviso.titulo}")
            }
        }
    }
}

// Dialogo para escribir el aviso
@Composable
private fun DialogoNuevoAviso(
    estado: AvisosUiState,
    alTitulo: (String) -> Unit,
    alMensaje: (String) -> Unit,
    alPublicar: () -> Unit,
    alCerrar: () -> Unit
) {
    val f = estado.formulario
    AlertDialog(
        onDismissRequest = { if (!f.enviando) alCerrar() },
        icon = { Icon(painterResource(R.drawable.ic_notificacion), contentDescription = null) },
        title = { Text("Nuevo aviso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Lo verán todos los estudiantes al abrir la app.", style = MaterialTheme.typography.bodyMedium)
                CampoValidado(
                    f.titulo, alTitulo, "Título *", f.errores.titulo,
                    maxCaracteres = AvisoValidator.TITULO_MAX
                )
                CampoValidado(
                    f.mensaje, alMensaje, "Mensaje *", f.errores.mensaje,
                    maxCaracteres = AvisoValidator.MENSAJE_MAX, unaLinea = false
                )
            }
        },
        confirmButton = {
            TextButton(onClick = alPublicar, enabled = !f.enviando) {
                if (f.enviando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Publicar")
            }
        },
        dismissButton = { TextButton(onClick = alCerrar, enabled = !f.enviando) { Text("Cancelar") } }
    )
}
