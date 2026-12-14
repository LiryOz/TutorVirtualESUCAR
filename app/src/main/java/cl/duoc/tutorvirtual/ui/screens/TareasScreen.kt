package cl.duoc.tutorvirtual.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.Asignatura
import cl.duoc.tutorvirtual.data.model.Tarea
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import cl.duoc.tutorvirtual.nativo.GestorAdjuntos
import cl.duoc.tutorvirtual.nativo.GestorFotos
import cl.duoc.tutorvirtual.ui.components.CampoFecha
import cl.duoc.tutorvirtual.ui.components.CampoValidado
import cl.duoc.tutorvirtual.ui.components.MensajeError
import cl.duoc.tutorvirtual.ui.components.SelectorFecha
import cl.duoc.tutorvirtual.validation.TareaValidator
import cl.duoc.tutorvirtual.viewmodel.TareaDetalleViewModel
import cl.duoc.tutorvirtual.viewmodel.TareaFormViewModel
import cl.duoc.tutorvirtual.viewmodel.TareasViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ícono según el formato (PDF / Word / imagen). */
private fun iconoDe(tipo: TipoAdjunto) = when (tipo) {
    TipoAdjunto.PDF, TipoAdjunto.WORD -> R.drawable.ic_documento
    TipoAdjunto.IMAGEN -> R.drawable.ic_galeria
}

// =====================================================================================
// LISTA
// =====================================================================================

@Composable
fun TareasScreen(
    abrirTarea: (Long) -> Unit,
    nuevaTarea: () -> Unit,
    viewModel: TareasViewModel = viewModel(factory = TareasViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            if (estado.puedePublicar) {
                ExtendedFloatingActionButton(
                    onClick = nuevaTarea,
                    icon = { Icon(painterResource(R.drawable.ic_agregar), contentDescription = null) },
                    text = { Text("Publicar tarea") }
                )
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Filtro por asignatura
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = estado.filtro == null, onClick = { viewModel.elegirFiltro(null) }, label = { Text("Todas") })
                Asignatura.entries.forEach { a ->
                    FilterChip(selected = estado.filtro == a, onClick = { viewModel.elegirFiltro(a) }, label = { Text(a.etiqueta) })
                }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!estado.cargando && estado.visibles.isEmpty()) {
                    item {
                        Text(
                            if (estado.todas.isEmpty()) "Aún no hay tareas publicadas."
                            else "No hay tareas para esta asignatura.",
                            style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(24.dp)
                        )
                    }
                }
                items(estado.visibles, key = { it.id }) { t ->
                    TarjetaTarea(t, { abrirTarea(t.id) }, Modifier.widthIn(max = 700.dp).animateItem())
                }
            }
        }
    }
}

@Composable
private fun TarjetaTarea(t: Tarea, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(t.asignatura.etiqueta, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(t.titulo, style = MaterialTheme.typography.titleLarge)
            Text(t.descripcion, style = MaterialTheme.typography.bodyMedium, maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                t.fechaEntrega?.let {
                    Icon(painterResource(R.drawable.ic_calendario), contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(it.format(formatoFecha), style = MaterialTheme.typography.labelMedium)
                }
                Icon(painterResource(R.drawable.ic_adjuntar), contentDescription = null, modifier = Modifier.size(18.dp))
                Text("${t.adjuntos.size} archivo(s)", style = MaterialTheme.typography.labelMedium)
            }
            Text("Publicado por ${t.autorNombre}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// =====================================================================================
// DETALLE
// =====================================================================================

@Composable
fun TareaDetalleScreen(
    tareaId: Long,
    editarTarea: (Long) -> Unit,
    verDocumento: (ruta: String, tipo: TipoAdjunto, mime: String) -> Unit,
    alEliminar: () -> Unit,
    viewModel: TareaDetalleViewModel = viewModel(factory = TareaDetalleViewModel.factory(tareaId))
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var adjuntoAEliminar by remember { mutableStateOf<Adjunto?>(null) }
    var confirmarEliminarTarea by remember { mutableStateOf(false) }
    var fotoPendiente by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(estado.mensaje) { estado.mensaje?.let { snackbar.showSnackbar(it); viewModel.mensajeMostrado() } }
    LaunchedEffect(estado.eliminada) { if (estado.eliminada) alEliminar() }

    // Archivo del teléfono → visor interno (PDF/imagen) o app externa de solo lectura (Word)
    LaunchedEffect(estado.abrir) {
        val pedido = estado.abrir ?: return@LaunchedEffect
        viewModel.archivoAbierto()
        if (pedido.adjunto.tipo.seVeDentroDeLaApp) {
            verDocumento(pedido.archivo.absolutePath, pedido.adjunto.tipo, pedido.adjunto.tipoMime)
        } else if (!GestorAdjuntos.abrirConOtraApp(context, pedido.archivo, pedido.adjunto.tipoMime)) {
            viewModel.avisar("Instala una app para ver documentos Word (por ejemplo, Microsoft Word o Google Docs)")
        }
    }

    // ---- Recursos nativos para agregar material (solo docentes) ----
    val elegirArchivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val archivo = withContext(Dispatchers.IO) { GestorAdjuntos.leer(context, uri) }
            if (archivo == null) viewModel.avisar("No se pudo leer el archivo") else viewModel.agregar(archivo)
        }
    }
    val tomarFoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val ruta = fotoPendiente
        fotoPendiente = null
        if (ok && ruta != null) scope.launch {
            val archivo = withContext(Dispatchers.IO) { GestorAdjuntos.leerFoto(ruta) }
            GestorFotos.eliminar(ruta)
            if (archivo != null) viewModel.agregar(archivo)
        } else GestorFotos.eliminar(ruta)
    }
    fun abrirCamara() {
        val archivo = GestorFotos.crearArchivo(context)
        fotoPendiente = archivo.absolutePath
        tomarFoto.launch(GestorFotos.uriPara(context, archivo))
    }
    val pedirCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) abrirCamara() else viewModel.avisar("Sin permiso de cámara. Puedes elegir una imagen desde tus archivos.")
    }

    Scaffold(contentWindowInsets = WindowInsets(0), snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        val tarea = estado.tarea
        if (tarea == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (estado.cargando) CircularProgressIndicator() else Text("Tarea no disponible")
            }
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(Modifier.widthIn(max = 700.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tarea.asignatura.etiqueta, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(tarea.titulo, style = MaterialTheme.typography.headlineSmall)
                    tarea.fechaEntrega?.let {
                        Text("Fecha de entrega: ${it.format(formatoFecha)}", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(tarea.descripcion, style = MaterialTheme.typography.bodyLarge)
                    Text("Publicado por ${tarea.autorNombre}", style = MaterialTheme.typography.bodySmall)
                    if (estado.puedeEditar) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { editarTarea(tarea.id) }) {
                                Icon(painterResource(R.drawable.ic_editar), contentDescription = null)
                                Text("Editar", Modifier.padding(start = 6.dp))
                            }
                            OutlinedButton(onClick = { confirmarEliminarTarea = true }) {
                                Icon(painterResource(R.drawable.ic_eliminar), contentDescription = null)
                                Text("Eliminar", Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text("Material (${tarea.adjuntos.size})", style = MaterialTheme.typography.titleMedium)
                    if (!estado.puedeEditar) {
                        Text("Toca un archivo para verlo. El material es de solo lectura.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(tarea.adjuntos, key = { it.id }) { a ->
                FilaAdjunto(
                    adjunto = a,
                    puedeEliminar = estado.puedeEditar,
                    alAbrir = { viewModel.abrir(a) },
                    alEliminar = { adjuntoAEliminar = a },
                    modifier = Modifier.widthIn(max = 700.dp).animateItem()
                )
            }
            if (estado.puedeEditar) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Agregar material", style = MaterialTheme.typography.titleMedium)
                            Text("PDF, Word (.doc/.docx) o imagen, máximo 10 MB. Se guarda en este teléfono.",
                                style = MaterialTheme.typography.bodySmall)
                            AnimatedContent(estado.guardando, label = "guardando") { guardando ->
                                if (guardando) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        CircularProgressIndicator(Modifier.size(24.dp))
                                        Text("Guardando en el teléfono...")
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { elegirArchivo.launch(TipoAdjunto.MIME_PERMITIDOS) }) {
                                            Icon(painterResource(R.drawable.ic_adjuntar), contentDescription = null)
                                            Text("Archivo", Modifier.padding(start = 6.dp))
                                        }
                                        OutlinedButton(onClick = {
                                            val permiso = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                                PackageManager.PERMISSION_GRANTED
                                            if (permiso) abrirCamara() else pedirCamara.launch(Manifest.permission.CAMERA)
                                        }) {
                                            Icon(painterResource(R.drawable.ic_camara), contentDescription = null)
                                            Text("Foto", Modifier.padding(start = 6.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    adjuntoAEliminar?.let { a ->
        AlertDialog(
            onDismissRequest = { adjuntoAEliminar = null },
            title = { Text("¿Quitar archivo?") },
            text = { Text("Los estudiantes dejarán de ver \"${a.nombreArchivo}\".") },
            confirmButton = { TextButton(onClick = { viewModel.eliminarAdjunto(a); adjuntoAEliminar = null }) { Text("Quitar") } },
            dismissButton = { TextButton(onClick = { adjuntoAEliminar = null }) { Text("Cancelar") } }
        )
    }
    if (confirmarEliminarTarea) {
        AlertDialog(
            onDismissRequest = { confirmarEliminarTarea = false },
            title = { Text("¿Eliminar tarea?") },
            text = { Text("Se eliminará la tarea y todo su material para todos los usuarios.") },
            confirmButton = { TextButton(onClick = { viewModel.eliminarTarea(); confirmarEliminarTarea = false }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { confirmarEliminarTarea = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun FilaAdjunto(
    adjunto: Adjunto,
    puedeEliminar: Boolean,
    alAbrir: () -> Unit,
    alEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(onClick = alAbrir, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(iconoDe(adjunto.tipo)), contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(adjunto.nombreArchivo, style = MaterialTheme.typography.titleSmall)
                Text("${adjunto.tipo.etiqueta} · ${adjunto.tamanoLegible}", style = MaterialTheme.typography.bodySmall)
            }
            Icon(painterResource(R.drawable.ic_ojo), contentDescription = "Ver ${adjunto.nombreArchivo}")
            if (puedeEliminar) {
                IconButton(onClick = alEliminar) {
                    Icon(painterResource(R.drawable.ic_eliminar), contentDescription = "Quitar ${adjunto.nombreArchivo}")
                }
            }
        }
    }
}

// =====================================================================================
// FORMULARIO
// =====================================================================================

@Composable
fun TareaFormScreen(
    tareaId: Long?,
    alGuardar: (Long) -> Unit,
    alCancelar: () -> Unit,
    viewModel: TareaFormViewModel = viewModel(factory = TareaFormViewModel.factory(tareaId))
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var eligiendoFecha by remember { mutableStateOf(false) }

    LaunchedEffect(estado.guardadaId) { estado.guardadaId?.let(alGuardar) }
    LaunchedEffect(estado.mensaje) { estado.mensaje?.let { snackbar.showSnackbar(it); viewModel.mensajeMostrado() } }

    Scaffold(contentWindowInsets = WindowInsets(0), snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        if (estado.cargando) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 700.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (estado.esEdicion) "Editar tarea" else "Publicar tarea", style = MaterialTheme.typography.headlineSmall)
                Text(
                    if (estado.esEdicion) "Los cambios se ven de inmediato en los celulares de los estudiantes."
                    else "Después de publicarla podrás adjuntar PDF, Word o fotos.",
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp)
                )
                CampoValidado(estado.titulo, viewModel::onTituloChange, "Título *", estado.errores.titulo,
                    icono = R.drawable.ic_tarea, ayuda = "Ej: Trabajo de Título I", maxCaracteres = TareaValidator.TITULO_MAX)
                CampoValidado(estado.descripcion, viewModel::onDescripcionChange, "Instrucciones *", estado.errores.descripcion,
                    icono = R.drawable.ic_pauta, unaLinea = false, maxCaracteres = TareaValidator.DESCRIPCION_MAX)
                CampoFecha(
                    estado.fechaEntrega, null, { eligiendoFecha = true },
                    etiqueta = "Fecha de entrega (opcional)", ayuda = "Déjala vacía si es solo material de lectura",
                    alLimpiar = { viewModel.onFechaChange(null) }
                )
                Text("Asignatura *", style = MaterialTheme.typography.titleMedium)
                Column(Modifier.selectableGroup()) {
                    Asignatura.entries.forEach { a ->
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(estado.asignatura == a, onClick = { viewModel.onAsignaturaChange(a) }, role = Role.RadioButton)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = estado.asignatura == a, onClick = null)
                            Text(a.etiqueta, Modifier.padding(start = 8.dp))
                        }
                    }
                }
                MensajeError(estado.errores.asignatura)
                Button(onClick = viewModel::guardar, enabled = !estado.guardando, modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp)) {
                    AnimatedContent(estado.guardando, label = "guardarTarea") { g ->
                        if (g) CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                        else Text(if (estado.esEdicion) "Guardar cambios" else "Publicar")
                    }
                }
                OutlinedButton(onClick = alCancelar, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
            }
        }
    }
    if (eligiendoFecha) {
        SelectorFecha(estado.fechaEntrega, { viewModel.onFechaChange(it); eligiendoFecha = false }, { eligiendoFecha = false })
    }
}

