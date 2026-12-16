package cl.duoc.tutorvirtual.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.TipoAdjunto
import cl.duoc.tutorvirtual.nativo.GestorAdjuntos
import cl.duoc.tutorvirtual.nativo.GestorFotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Visor de SOLO LECTURA dentro de la app:
 *  - PDF: cada pagina se dibuja como imagen con PdfRenderer (API nativa de Android).
 *  - Imagen: se muestra con zoom (pellizcar).
 * No hay ningun control para editar: el estudiante no puede modificar el material.
 */
@Composable
fun VisorDocumentoScreen(ruta: String, tipo: TipoAdjunto, mime: String) {
    val context = LocalContext.current
    val archivo = remember(ruta) { File(ruta) }
    var sinApp by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_candado), contentDescription = null)
                Text(
                    if (sinApp) "No hay una app instalada para abrir este archivo" else "Documento de solo lectura",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f).padding(start = 8.dp)
                )
                TextButton(onClick = { sinApp = !GestorAdjuntos.abrirConOtraApp(context, archivo, mime) }) { Text("Abrir con...") }
            }
        }
        when (tipo) {
            TipoAdjunto.PDF -> VisorPdf(archivo)
            TipoAdjunto.IMAGEN -> VisorImagen(archivo)
            TipoAdjunto.WORD -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Los documentos Word se abren con una app externa en modo solo lectura (botón \"Abrir con...\").")
            }
        }
    }
}

// Muestra las paginas del PDF como imagenes (solo lectura)
@Composable
private fun VisorPdf(archivo: File) {
    // Abrimos el PDF una vez y lo cerramos al salir de la pantalla (DisposableEffect)
    val renderer = remember(archivo) {
        try {
            PdfRenderer(ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY))
        } catch (e: Exception) {
            null
        }
    }
    // PdfRenderer solo permite una pagina abierta a la vez: el Mutex ordena los turnos
    val candado = remember { Mutex() }
    DisposableEffect(renderer) { onDispose { renderer?.close() } }

    if (renderer == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No se pudo abrir el PDF") }
        return
    }
    LazyColumn(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(renderer.pageCount) { indice ->
            val pagina by produceState<ImageBitmap?>(null, indice) {
                value = withContext(Dispatchers.IO) {
                    candado.withLock {
                        renderer.openPage(indice).use { p ->
                            // Ancho fijo de 1200 px: buena nitidez sin gastar demasiada memoria
                            val ancho = 1200
                            val alto = (ancho.toFloat() * p.height / p.width).toInt()
                            val bmp = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(AndroidColor.WHITE)
                            p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp.asImageBitmap()
                        }
                    }
                }
            }
            Card {
                Column {
                    val bmp = pagina
                    if (bmp == null) {
                        Box(Modifier.fillMaxWidth().aspectRatio(0.707f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        Image(bmp, contentDescription = "Página ${indice + 1}", contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth())
                    }
                    Text("Página ${indice + 1} de ${renderer.pageCount}", style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(8.dp).align(Alignment.CenterHorizontally))
                }
            }
        }
    }
}

// Muestra la imagen con zoom
@Composable
private fun VisorImagen(archivo: File) {
    val imagen by produceState<ImageBitmap?>(null, archivo) {
        value = withContext(Dispatchers.IO) { GestorFotos.cargarMiniatura(archivo.absolutePath, ladoMaximo = 2000) }
    }
    var escala by remember { mutableFloatStateOf(1f) }
    var desplazamiento by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val transformacion = rememberTransformableState { zoom, mover, _ ->
        escala = (escala * zoom).coerceIn(1f, 5f)
        desplazamiento = if (escala == 1f) androidx.compose.ui.geometry.Offset.Zero else desplazamiento + mover
    }
    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black), contentAlignment = Alignment.Center) {
        val bmp = imagen
        if (bmp == null) CircularProgressIndicator()
        else Image(
            bmp, contentDescription = "Imagen adjunta",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .transformable(transformacion)
                .graphicsLayer(scaleX = escala, scaleY = escala, translationX = desplazamiento.x, translationY = desplazamiento.y)
        )
    }
}
