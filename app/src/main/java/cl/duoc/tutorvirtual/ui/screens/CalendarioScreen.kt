package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.CategoriaEvento
import cl.duoc.tutorvirtual.data.model.EventoCalendario
import cl.duoc.tutorvirtual.ui.components.ChipCategoria
import cl.duoc.tutorvirtual.ui.components.ColorFeriado
import cl.duoc.tutorvirtual.ui.components.Punto
import cl.duoc.tutorvirtual.ui.components.colorDeCategoria
import cl.duoc.tutorvirtual.viewmodel.CalendarioUiState
import cl.duoc.tutorvirtual.viewmodel.CalendarioViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ES = Locale.forLanguageTag("es-CL")
private val formatoDia = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES)
private val formatoCorto = DateTimeFormatter.ofPattern("dd-MM")

// "Diciembre 2026" a partir del mes
fun nombreMes(mes: YearMonth): String =
    mes.month.getDisplayName(TextStyle.FULL, ES).replaceFirstChar { it.uppercase() } + " " + mes.year

/** "24-04-2026" o "06-07 al 17-07-2026". */
fun rangoEvento(e: EventoCalendario): String =
    if (e.esDeUnDia) e.fechaInicio.format(formatoFecha)
    else "${e.fechaInicio.format(formatoCorto)} al ${e.fechaFin.format(formatoFecha)}"

/**
 * Calendario academico ESUCAR 2026 dibujado como grilla mensual.
 * Estudiante: solo consulta. Docentes: crean, editan y eliminan actividades.
 */
@Composable
fun CalendarioScreen(
    nuevaActividad: (LocalDate) -> Unit,
    editarActividad: (Long) -> Unit,
    viewModel: CalendarioViewModel = viewModel(factory = CalendarioViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var aEliminar by remember { mutableStateOf<EventoCalendario?>(null) }

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let { snackbar.showSnackbar(it); viewModel.mensajeMostrado() }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            // Solo los roles docentes ven el boton (polimorfismo de Rol)
            if (estado.puedeEditar) {
                ExtendedFloatingActionButton(
                    onClick = { nuevaActividad(estado.seleccionado) },
                    icon = { Icon(painterResource(R.drawable.ic_agregar), contentDescription = null) },
                    text = { Text("Nueva actividad") }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                CabeceraMes(
                    estado = estado,
                    anterior = viewModel::mesAnterior,
                    siguiente = viewModel::mesSiguiente,
                    hoy = viewModel::irAHoy,
                    sincronizar = viewModel::sincronizar
                )
            }
            item {
                GrillaMes(estado, viewModel::seleccionar, viewModel::mesAnterior, viewModel::mesSiguiente)
            }
            item { Leyenda(estado.filtro, estado.avisoFeriados, viewModel::filtrar) }

            // ---------- Dia seleccionado ----------
            item {
                Text(
                    estado.seleccionado.format(formatoDia).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 700.dp).padding(top = 8.dp)
                )
            }
            estado.feriadoDelDia?.let { feriado ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ColorFeriado, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 700.dp)
                    ) {
                        Text("Feriado nacional: ${feriado.nombre}", Modifier.padding(12.dp), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            if (estado.eventosDelDia.isEmpty() && estado.feriadoDelDia == null) {
                item {
                    Text("Sin actividades este día.", style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 700.dp))
                }
            }
            items(estado.eventosDelDia, key = { "dia_${it.id}" }) { e ->
                TarjetaEvento(e, estado.puedeEditar, { editarActividad(e.id) }, { aEliminar = e },
                    Modifier.widthIn(max = 700.dp).animateItem())
            }

            // ---------- Todo el mes ----------
            item {
                val tipo = estado.filtro?.let { " · ${it.etiqueta}" }.orEmpty()
                Text("Actividades de ${nombreMes(estado.mes)}$tipo (${estado.eventosDelMes.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 700.dp).padding(top = 12.dp))
            }
            items(estado.eventosDelMes, key = { "mes_${it.id}" }) { e ->
                TarjetaEvento(e, estado.puedeEditar, { editarActividad(e.id) }, { aEliminar = e },
                    Modifier.widthIn(max = 700.dp).animateItem(), compacta = true,
                    alTocar = { viewModel.seleccionar(maxOf(e.fechaInicio, estado.mes.atDay(1))) })
            }
        }
    }

    aEliminar?.let { e ->
        AlertDialog(
            onDismissRequest = { aEliminar = null },
            icon = { Icon(painterResource(R.drawable.ic_eliminar), contentDescription = null) },
            title = { Text("¿Eliminar actividad?") },
            text = { Text("Se eliminará \"${e.titulo}\" (${rangoEvento(e)}) para todos los usuarios.") },
            confirmButton = { TextButton(onClick = { viewModel.eliminar(e); aEliminar = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { aEliminar = null }) { Text("Cancelar") } }
        )
    }
}

// Fila de arriba: flechas, nombre del mes, Hoy y sincronizar
@Composable
private fun CabeceraMes(
    estado: CalendarioUiState,
    anterior: () -> Unit,
    siguiente: () -> Unit,
    hoy: () -> Unit,
    sincronizar: () -> Unit
) {
    // Icono de sincronizar que gira mientras se descargan datos (animacion infinita)
    val giro = rememberInfiniteTransition(label = "giro")
    val angulo by giro.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "angulo")

    Row(Modifier.fillMaxWidth().widthIn(max = 700.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = anterior) { Icon(painterResource(R.drawable.ic_anterior), contentDescription = "Mes anterior") }
        AnimatedContent(estado.mes, label = "tituloMes", modifier = Modifier.weight(1f)) { mes ->
            Text(nombreMes(mes), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        IconButton(onClick = siguiente) { Icon(painterResource(R.drawable.ic_siguiente), contentDescription = "Mes siguiente") }
        TextButton(onClick = hoy) { Text("Hoy") }
        IconButton(onClick = sincronizar, enabled = !estado.sincronizando) {
            Icon(
                painterResource(R.drawable.ic_sincronizar),
                contentDescription = "Actualizar desde el servidor",
                modifier = if (estado.sincronizando) Modifier.rotate(angulo) else Modifier
            )
        }
    }
}

// Grilla de lunes a domingo; se puede deslizar para cambiar de mes
@Composable
private fun GrillaMes(
    estado: CalendarioUiState,
    seleccionar: (LocalDate) -> Unit,
    anterior: () -> Unit,
    siguiente: () -> Unit
) {
    var arrastre by remember { mutableStateOf(0f) }
    Card(
        Modifier
            .fillMaxWidth()
            .widthIn(max = 700.dp)
            // Deslizar con el dedo a izquierda/derecha cambia de mes
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (arrastre > 120) anterior() else if (arrastre < -120) siguiente()
                        arrastre = 0f
                    },
                    onHorizontalDrag = { _, delta -> arrastre += delta }
                )
            }
    ) {
        Column(Modifier.padding(8.dp)) {
            Row(Modifier.fillMaxWidth()) {
                listOf("L", "M", "M", "J", "V", "S", "D").forEach {
                    Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
            AnimatedContent(
                targetState = estado.mes,
                transitionSpec = {
                    val avanza = targetState > initialState
                    (slideInHorizontally { if (avanza) it else -it } + fadeIn()) togetherWith
                        (slideOutHorizontally { if (avanza) -it else it } + fadeOut())
                },
                label = "grillaMes"
            ) { mes ->
                val celdas = if (mes == estado.mes) estado.celdas else estado.copy(mes = mes).celdas
                Column {
                    celdas.chunked(7).forEach { semana ->
                        Row(Modifier.fillMaxWidth()) {
                            semana.forEach { fecha ->
                                Box(Modifier.weight(1f).aspectRatio(0.9f)) {
                                    if (fecha != null) CeldaDia(fecha, estado, seleccionar)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Un dia de la grilla con sus puntitos de colores
@Composable
private fun CeldaDia(fecha: LocalDate, estado: CalendarioUiState, seleccionar: (LocalDate) -> Unit) {
    val seleccionado = fecha == estado.seleccionado
    val esHoy = fecha == estado.hoy
    val feriado = estado.esFeriado(fecha)
    val categorias = estado.categoriasDe(fecha)
    val fondo by animateColorAsState(
        if (seleccionado) MaterialTheme.colorScheme.primary else Color.Transparent, label = "fondoDia"
    )
    val colorTexto = when {
        seleccionado -> MaterialTheme.colorScheme.onPrimary
        feriado || fecha.dayOfWeek.value == 7 -> ColorFeriado
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(
        Modifier
            .fillMaxSize()
            .padding(2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(fondo)
            .then(if (esHoy && !seleccionado) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)) else Modifier)
            .clickable { seleccionar(fecha) }
            .semantics {
                contentDescription = "${fecha.dayOfMonth}" + (if (feriado) ", feriado" else "") +
                    (if (categorias.isNotEmpty()) ", ${categorias.size} tipo(s) de actividad" else "")
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            fecha.dayOfMonth.toString(),
            color = colorTexto,
            fontWeight = if (esHoy || feriado) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodyLarge
        )
        Row(Modifier.height(10.dp), verticalAlignment = Alignment.CenterVertically) {
            categorias.forEach { Punto(if (seleccionado) Color.White else colorDeCategoria(it)) }
            if (feriado) Punto(if (seleccionado) Color.White else ColorFeriado)
        }
    }
}

// Chips de colores: tocar uno filtra el calendario por ese tipo
@Composable
private fun Leyenda(filtro: CategoriaEvento?, aviso: String?, filtrar: (CategoriaEvento?) -> Unit) {
    Column(Modifier.fillMaxWidth().widthIn(max = 700.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            if (filtro == null) "Toca un tipo para filtrar el calendario"
            else "Mostrando solo: ${filtro.etiqueta} (toca de nuevo para ver todo)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ChipFiltro("Todas", MaterialTheme.colorScheme.primary, filtro == null) { filtrar(null) }
            CategoriaEvento.entries.forEach { c ->
                ChipFiltro(c.etiqueta, colorDeCategoria(c), filtro == c) { filtrar(c) }
            }
            Box(Modifier.clip(RoundedCornerShape(50)).background(ColorFeriado).padding(horizontal = 10.dp, vertical = 3.dp)) {
                Text("Feriado (API)", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
        }
        AnimatedVisibility(aviso != null) {
            Text(aviso.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

/** Chip de la leyenda que funciona como filtro: relleno si esta activo, contorno si no. */
@Composable
private fun ChipFiltro(texto: String, color: Color, activo: Boolean, alTocar: () -> Unit) {
    val fondo by animateColorAsState(if (activo) color else Color.Transparent, label = "chipFiltro")
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(fondo)
            .border(1.5.dp, color, RoundedCornerShape(50))
            .clickable(onClick = alTocar)
            .semantics { contentDescription = "Filtrar por $texto" + if (activo) ", activo" else "" }
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(texto, color = if (activo) Color.White else color, style = MaterialTheme.typography.labelMedium)
    }
}

// Tarjeta de una actividad (con editar y borrar para docentes)
@Composable
private fun TarjetaEvento(
    e: EventoCalendario,
    puedeEditar: Boolean,
    alEditar: () -> Unit,
    alEliminar: () -> Unit,
    modifier: Modifier = Modifier,
    compacta: Boolean = false,
    alTocar: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.fillMaxWidth().then(if (alTocar != null) Modifier.clickable(onClick = alTocar) else Modifier)
    ) {
        Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
            // Franja de color de la categoria
            Box(Modifier.width(6.dp).fillMaxHeight().background(colorDeCategoria(e.categoria)))
            Column(Modifier.weight(1f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(e.titulo, style = if (compacta) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ChipCategoria(e.categoria)
                    Text(rangoEvento(e), style = MaterialTheme.typography.labelMedium)
                }
                if (!compacta) {
                    e.descripcion?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    e.actualizadoPor?.let {
                        Text("Actualizado por: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (puedeEditar) {
                Column {
                    IconButton(onClick = alEditar) { Icon(painterResource(R.drawable.ic_editar), contentDescription = "Editar ${e.titulo}") }
                    IconButton(onClick = alEliminar) { Icon(painterResource(R.drawable.ic_eliminar), contentDescription = "Eliminar ${e.titulo}") }
                }
            }
        }
    }
}

// =====================================================================================
// FORMULARIO DE ACTIVIDAD (docentes)
// =====================================================================================

// Formulario para crear o editar una actividad (docentes)
@Composable
fun EventoFormScreen(
    eventoId: Long?,
    fechaSugerida: LocalDate?,
    alTerminar: () -> Unit,
    viewModel: cl.duoc.tutorvirtual.viewmodel.EventoFormViewModel =
        viewModel(factory = cl.duoc.tutorvirtual.viewmodel.EventoFormViewModel.factory(eventoId, fechaSugerida))
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var eligiendo by remember { mutableStateOf<String?>(null) }   // "inicio" | "fin"

    LaunchedEffect(estado.guardado) { if (estado.guardado) alTerminar() }
    LaunchedEffect(estado.mensaje) { estado.mensaje?.let { snackbar.showSnackbar(it); viewModel.mensajeMostrado() } }

    Scaffold(contentWindowInsets = WindowInsets(0), snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 700.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (estado.esEdicion) "Editar actividad" else "Nueva actividad", style = MaterialTheme.typography.headlineSmall)
                Text("Los cambios se publican para todos los usuarios.", style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp))
                cl.duoc.tutorvirtual.ui.components.CampoValidado(
                    estado.titulo, viewModel::onTituloChange, "Nombre de la actividad *", estado.errores.titulo,
                    icono = R.drawable.ic_calendario, maxCaracteres = cl.duoc.tutorvirtual.validation.EventoValidator.TITULO_MAX
                )
                cl.duoc.tutorvirtual.ui.components.CampoValidado(
                    estado.descripcion, viewModel::onDescripcionChange, "Detalle (opcional)", estado.errores.descripcion,
                    icono = R.drawable.ic_pauta, unaLinea = false,
                    maxCaracteres = cl.duoc.tutorvirtual.validation.EventoValidator.DESCRIPCION_MAX
                )
                cl.duoc.tutorvirtual.ui.components.CampoFecha(
                    estado.fechaInicio, estado.errores.fechaInicio, { eligiendo = "inicio" }, etiqueta = "Fecha de inicio *"
                )
                cl.duoc.tutorvirtual.ui.components.CampoFecha(
                    estado.fechaFin, estado.errores.fechaFin, { eligiendo = "fin" }, etiqueta = "Fecha de término *",
                    ayuda = "Igual al inicio si dura un solo día"
                )
                Text("Tipo de actividad", style = MaterialTheme.typography.titleMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoriaEvento.entries.forEach { c ->
                        val elegida = c == estado.categoria
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (elegida) colorDeCategoria(c) else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { viewModel.onCategoriaChange(c) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(c.etiqueta, color = if (elegida) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                androidx.compose.material3.Button(
                    onClick = viewModel::guardar,
                    enabled = !estado.guardando,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(52.dp)
                ) {
                    AnimatedContent(estado.guardando, label = "guardarEvento") { g ->
                        if (g) androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                        else Text(if (estado.esEdicion) "Guardar cambios" else "Publicar actividad")
                    }
                }
                OutlinedButton(onClick = alTerminar, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
            }
        }
    }

    when (eligiendo) {
        "inicio" -> cl.duoc.tutorvirtual.ui.components.SelectorFecha(estado.fechaInicio, { viewModel.onInicioChange(it); eligiendo = null }, { eligiendo = null })
        "fin" -> cl.duoc.tutorvirtual.ui.components.SelectorFecha(estado.fechaFin ?: estado.fechaInicio, { viewModel.onFinChange(it); eligiendo = null }, { eligiendo = null })
    }
}
