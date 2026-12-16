package cl.duoc.tutorvirtual.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.Adjunto
import cl.duoc.tutorvirtual.data.model.Comentario
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import cl.duoc.tutorvirtual.nativo.GestorAdjuntos
import cl.duoc.tutorvirtual.nativo.GestorFotos
import cl.duoc.tutorvirtual.ui.components.ChipEstado
import cl.duoc.tutorvirtual.validation.ComentarioValidator
import cl.duoc.tutorvirtual.viewmodel.HitoDetalleUiState
import cl.duoc.tutorvirtual.viewmodel.HitoDetalleViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val formatoHora: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM HH:mm")

/**
 * Detalle del hito + material del profesor + conversacion.
 *  - Profesor guia / administrador: deja material (PDF, Word o imagen) y responde (burbujas en verde).
 *  - Estudiante: abre el material, comenta avances o dudas y adjunta su archivo (max. 10 MB).
 *  - Visita: solo lee.
 */
@Composable
fun HitoDetalleScreen(
    hitoId: Long,
    editarHito: (Long) -> Unit,
    verDocumento: (ruta: String, tipo: TipoAdjunto, mime: String) -> Unit,
    viewModel: HitoDetalleViewModel = viewModel(key = "hito_$hitoId", factory = HitoDetalleViewModel.factory(hitoId))
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val lista = rememberLazyListState()
    var comentarioABorrar by remember { mutableStateOf<Comentario?>(null) }
    var materialABorrar by remember { mutableStateOf<Adjunto?>(null) }
    // Ruta de la foto que se esta tomando (se guarda por si se gira la pantalla)
    var fotoPendiente by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(estado.borrador.mensaje) {
        estado.borrador.mensaje?.let { snackbar.showSnackbar(it); viewModel.mensajeMostrado() }
    }
    // Al llegar un comentario nuevo se baja hasta el final de la conversacion
    LaunchedEffect(estado.comentarios.size) {
        if (estado.comentarios.isNotEmpty()) lista.animateScrollToItem(estado.comentarios.size)
    }

    // Selector de archivos del sistema (no necesita permisos de almacenamiento)
    val elegirArchivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            viewModel.adjuntar(withContext(Dispatchers.IO) { GestorAdjuntos.leer(context, uri) })
        }
    }

    // ---- Material del profesor: archivo del telefono ----
    val elegirMaterial = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            viewModel.agregarMaterial(withContext(Dispatchers.IO) { GestorAdjuntos.leer(context, uri) })
        }
    }
    // ---- Material del profesor: foto con la camara ----
    val tomarFoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val ruta = fotoPendiente
        fotoPendiente = null
        if (ok && ruta != null) scope.launch {
            val archivo = withContext(Dispatchers.IO) { GestorAdjuntos.leerFoto(ruta) }
            GestorFotos.eliminar(ruta)            // la copia temporal ya no se necesita
            viewModel.agregarMaterial(archivo)
        } else GestorFotos.eliminar(ruta)
    }
    // Crea el archivo de la foto y abre la camara
    fun abrirCamara() {
        val archivo = GestorFotos.crearArchivo(context)
        fotoPendiente = archivo.absolutePath
        tomarFoto.launch(GestorFotos.uriPara(context, archivo))
    }
    // Se pide el permiso de camara solo si hace falta
    val pedirCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) abrirCamara() else viewModel.avisar("Sin permiso de cámara. Puedes elegir una imagen desde tus archivos.")
    }

    // PDF e imagen se ven en la app; Word se abre con otra app
    fun abrir(adjunto: Adjunto) {
        if (adjunto.tipo.seVeDentroDeLaApp) verDocumento(adjunto.ruta, adjunto.tipo, adjunto.tipoMime)
        else if (!GestorAdjuntos.abrirConOtraApp(context, File(adjunto.ruta), adjunto.tipoMime)) {
            scope.launch { snackbar.showSnackbar("No hay una app instalada para abrir este archivo") }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        val hito = estado.hito
        if (estado.cargando || hito == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (estado.cargando) CircularProgressIndicator() else Text("Este hito ya no existe.")
            }
            return@Scaffold
        }

        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            LazyColumn(
                state = lista,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Column(Modifier.widthIn(max = 700.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TarjetaResumenHito(hito, estado.hoy, estado.puedeEditarHito, abrirEvidencia = { abrir(it) }) {
                            editarHito(hito.id)
                        }
                        // Material del profesor (va dentro del primer item para no mover la conversacion)
                        SeccionMaterial(
                            estado = estado,
                            alAbrir = { abrir(it) },
                            alQuitar = { materialABorrar = it },
                            alElegirArchivo = { elegirMaterial.launch(TipoAdjunto.MIME_PERMITIDOS) },
                            alTomarFoto = {
                                val permiso = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                    PackageManager.PERMISSION_GRANTED
                                if (permiso) abrirCamara() else pedirCamara.launch(Manifest.permission.CAMERA)
                            }
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(painterResource(R.drawable.ic_comentario), contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary)
                            Text("Conversación", style = MaterialTheme.typography.titleMedium)
                            Text("(${estado.comentarios.size})", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (estado.comentarios.isEmpty()) {
                            Text(
                                if (estado.puedeComentar) "Aún no hay comentarios. Cuenta tus avances o dudas, " +
                                    "o responde como profesor guía."
                                else "Aún no hay comentarios en este hito.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                items(estado.comentarios, key = { it.id }) { c ->
                    BurbujaComentario(
                        comentario = c,
                        esMio = c.esMio(estado.miCorreo),
                        puedeBorrar = estado.puedeBorrar(c),
                        alAbrirAdjunto = { abrir(it) },
                        alBorrar = { comentarioABorrar = c },
                        modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth().animateItem()
                    )
                }
            }

            if (estado.puedeComentar) {
                BarraEscribir(
                    estado = estado,
                    alCambiar = viewModel::onTextoChange,
                    alAdjuntar = { elegirArchivo.launch(TipoAdjunto.MIME_PERMITIDOS) },
                    alQuitarArchivo = viewModel::quitarArchivo,
                    alEnviar = viewModel::enviar
                )
            }
        }
    }

    // Confirmacion antes de quitar un archivo del material
    materialABorrar?.let { a ->
        AlertDialog(
            onDismissRequest = { materialABorrar = null },
            icon = { Icon(painterResource(R.drawable.ic_eliminar), contentDescription = null) },
            title = { Text("¿Quitar archivo?") },
            text = { Text("El estudiante dejará de ver \"${a.nombreArchivo}\" en este hito.") },
            confirmButton = { TextButton(onClick = { viewModel.eliminarMaterial(a); materialABorrar = null }) { Text("Quitar") } },
            dismissButton = { TextButton(onClick = { materialABorrar = null }) { Text("Cancelar") } }
        )
    }

    comentarioABorrar?.let { c ->
        AlertDialog(
            onDismissRequest = { comentarioABorrar = null },
            icon = { Icon(painterResource(R.drawable.ic_eliminar), contentDescription = null) },
            title = { Text("¿Eliminar comentario?") },
            text = { Text(if (c.adjunto != null) "También se borrará el archivo adjunto." else "No se puede deshacer.") },
            confirmButton = { TextButton(onClick = { viewModel.eliminar(c); comentarioABorrar = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { comentarioABorrar = null }) { Text("Cancelar") } }
        )
    }
}

/** Icono segun el formato del archivo (PDF / Word / imagen). */
private fun iconoDe(tipo: TipoAdjunto) = when (tipo) {
    TipoAdjunto.PDF, TipoAdjunto.WORD -> R.drawable.ic_documento
    TipoAdjunto.IMAGEN -> R.drawable.ic_galeria
}

/**
 * Lista de archivos que dejo el profesor en el hito.
 * El estudiante solo los abre (modo lectura); el profesor y el admin ademas suben y quitan.
 */
@Composable
private fun SeccionMaterial(
    estado: HitoDetalleUiState,
    alAbrir: (Adjunto) -> Unit,
    alQuitar: (Adjunto) -> Unit,
    alElegirArchivo: () -> Unit,
    alTomarFoto: () -> Unit
) {
    // El estudiante no ve la seccion si el hito no tiene material
    if (estado.material.isEmpty() && !estado.puedeSubirMaterial) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(R.drawable.ic_adjuntar), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Material del profesor", style = MaterialTheme.typography.titleMedium)
            Text("(${estado.material.size})", style = MaterialTheme.typography.bodyMedium)
        }
        if (estado.material.isNotEmpty() && !estado.puedeSubirMaterial) {
            Text("Toca un archivo para verlo. El material es de solo lectura.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Una fila por archivo
        estado.material.forEach { a ->
            FilaMaterial(a, estado.puedeSubirMaterial, alAbrir = { alAbrir(a) }, alQuitar = { alQuitar(a) })
        }
        // Botones para subir (solo profesor guia y administrador)
        if (estado.puedeSubirMaterial) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Agregar material", style = MaterialTheme.typography.titleSmall)
                    Text("PDF, Word (.doc/.docx) o imagen, máximo 10 MB.", style = MaterialTheme.typography.bodySmall)
                    if (estado.subiendoMaterial) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(Modifier.size(24.dp))
                            Text("Guardando archivo...")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = alElegirArchivo) {
                                Icon(painterResource(R.drawable.ic_adjuntar), contentDescription = null, Modifier.size(18.dp))
                                Text("Archivo", Modifier.padding(start = 6.dp))
                            }
                            OutlinedButton(onClick = alTomarFoto) {
                                Icon(painterResource(R.drawable.ic_camara), contentDescription = null, Modifier.size(18.dp))
                                Text("Foto", Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(top = 4.dp))
    }
}

/** Fila de un archivo: icono, nombre, tamano y (si se puede) boton para quitarlo. */
@Composable
private fun FilaMaterial(adjunto: Adjunto, puedeQuitar: Boolean, alAbrir: () -> Unit, alQuitar: () -> Unit) {
    Card(onClick = alAbrir, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(iconoDe(adjunto.tipo)), contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(adjunto.nombreArchivo, style = MaterialTheme.typography.titleSmall)
                val autor = adjunto.autorNombre.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                Text("${adjunto.tipo.etiqueta} · ${adjunto.tamanoLegible}$autor", style = MaterialTheme.typography.bodySmall)
            }
            Icon(painterResource(R.drawable.ic_ojo), contentDescription = "Ver ${adjunto.nombreArchivo}")
            if (puedeQuitar) {
                IconButton(onClick = alQuitar) {
                    Icon(painterResource(R.drawable.ic_eliminar), contentDescription = "Quitar ${adjunto.nombreArchivo}")
                }
            }
        }
    }
}

/** Datos del hito arriba de la conversacion, con boton para editarlo. */
@Composable
private fun TarjetaResumenHito(
    hito: Hito,
    hoy: LocalDate,
    puedeEditar: Boolean,
    abrirEvidencia: (Adjunto) -> Unit,
    alEditar: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(hito.titulo, style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ChipEstado(hito.estado)
                Text(
                    "${hito.fechaLimite.format(formatoFecha)} · ${textoPlazo(hito, hoy)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (hito.estaVencido(hoy) || hito.estaPorVencer(hoy)) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (hito.descripcion.isNotBlank()) Text(hito.descripcion, style = MaterialTheme.typography.bodyMedium)
            Text("Formato: ${hito.formatoRequerido}", style = MaterialTheme.typography.bodyMedium)
            hito.fotoEvidencia?.let { ruta ->
                AssistChip(
                    onClick = { abrirEvidencia(Adjunto(0, "Foto de evidencia", "image/jpeg", TipoAdjunto.IMAGEN, 0, ruta)) },
                    label = { Text("Ver foto de evidencia") },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_galeria), contentDescription = null, Modifier.size(18.dp)) }
                )
            }
            if (puedeEditar) {
                OutlinedButton(onClick = alEditar) {
                    Icon(painterResource(R.drawable.ic_editar), contentDescription = null, Modifier.size(18.dp))
                    Text("Editar hito", Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/** Burbuja de chat: las propias a la derecha; las del docente en verde. */
@Composable
private fun BurbujaComentario(
    comentario: Comentario,
    esMio: Boolean,
    puedeBorrar: Boolean,
    alAbrirAdjunto: (Adjunto) -> Unit,
    alBorrar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = MaterialTheme.colorScheme
    val fondo = when {
        comentario.esDocente -> colores.primaryContainer
        esMio -> colores.secondaryContainer
        else -> colores.surfaceContainerHigh
    }
    val forma = if (esMio) RoundedCornerShape(18.dp, 4.dp, 18.dp, 18.dp) else RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp)

    Row(modifier, horizontalArrangement = if (esMio) Arrangement.End else Arrangement.Start) {
        Surface(color = fondo, shape = forma, modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.88f)) {
            Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(28.dp).background(if (comentario.esDocente) colores.primary else colores.tertiary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            comentario.autorNombre.trim().firstOrNull()?.uppercase() ?: "?",
                            color = if (comentario.esDocente) colores.onPrimary else colores.onTertiary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        Text(if (esMio) "Tú" else comentario.autorNombre, style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold)
                        Text("${comentario.autorRol} · ${comentario.fecha.format(formatoHora)}",
                            style = MaterialTheme.typography.labelMedium)
                    }
                    if (puedeBorrar) {
                        IconButton(onClick = alBorrar, modifier = Modifier.size(36.dp)) {
                            Icon(painterResource(R.drawable.ic_eliminar), contentDescription = "Eliminar comentario",
                                modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (comentario.texto.isNotBlank()) {
                    Text(comentario.texto, style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 6.dp, end = 8.dp))
                }
                comentario.adjunto?.let { a ->
                    AssistChip(
                        onClick = { alAbrirAdjunto(a) },
                        label = { Text("${a.nombreArchivo} · ${a.tamanoLegible}", maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                painterResource(if (a.tipo == TipoAdjunto.IMAGEN) R.drawable.ic_galeria else R.drawable.ic_documento),
                                contentDescription = null, Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.padding(top = 4.dp, end = 8.dp)
                    )
                }
            }
        }
    }
}

/** Cuadro para escribir: adjuntar, texto y enviar. Muestra el archivo elegido antes de enviarlo. */
@Composable
private fun BarraEscribir(
    estado: HitoDetalleUiState,
    alCambiar: (String) -> Unit,
    alAdjuntar: () -> Unit,
    alQuitarArchivo: () -> Unit,
    alEnviar: () -> Unit
) {
    val b = estado.borrador
    Surface(tonalElevation = 3.dp, shadowElevation = 6.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
            AnimatedVisibility(b.archivo != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                b.archivo?.let { a ->
                    InputChip(
                        selected = false,
                        onClick = alQuitarArchivo,
                        label = { Text(a.nombre, maxLines = 1) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_adjuntar), contentDescription = null, Modifier.size(18.dp)) },
                        trailingIcon = { Icon(painterResource(R.drawable.ic_cerrar), contentDescription = "Quitar archivo", Modifier.size(18.dp)) },
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = alAdjuntar, enabled = !b.enviando) {
                    Icon(painterResource(R.drawable.ic_adjuntar), contentDescription = "Adjuntar archivo (PDF, Word o imagen)")
                }
                OutlinedTextField(
                    value = b.texto,
                    onValueChange = { if (it.length <= ComentarioValidator.TEXTO_MAX) alCambiar(it) },
                    placeholder = { Text("Escribe un avance, duda o respuesta…") },
                    isError = b.error != null,
                    supportingText = b.error?.let { { Text(it) } },
                    maxLines = 4,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f)
                )
                FilledIconButton(onClick = alEnviar, enabled = !b.enviando, modifier = Modifier.padding(start = 6.dp)) {
                    if (b.enviando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Icon(painterResource(R.drawable.ic_enviar), contentDescription = "Enviar comentario")
                }
            }
        }
    }
}
