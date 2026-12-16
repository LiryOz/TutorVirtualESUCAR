package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.ui.components.ChipEstado
import cl.duoc.tutorvirtual.ui.components.ProgresoAnimado
import cl.duoc.tutorvirtual.ui.components.Punto
import cl.duoc.tutorvirtual.ui.components.colorDeCategoria
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import cl.duoc.tutorvirtual.ui.components.EntradaEscalonada
import cl.duoc.tutorvirtual.ui.components.FondoAnimado
import cl.duoc.tutorvirtual.ui.navigation.Rutas
import cl.duoc.tutorvirtual.viewmodel.InicioViewModel

/** Panel de inicio: saludo, avisos del profesor, alertas de plazos, avance, proximo hito y accesos rapidos. */
@Composable
fun InicioScreen(
    irA: (String) -> Unit,
    abrirHito: (Long) -> Unit,
    viewModel: InicioViewModel = viewModel(factory = InicioViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Para mostrar mensajes cortos abajo (ej: "Aviso publicado")
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    if (estado.cargando) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 700.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {

            // Las tarjetas entran una tras otra (EntradaEscalonada)
            var i = 0

            // Saludo (jerarquia visual: lo mas importante arriba y mas grande)
            EntradaEscalonada(i++) {
                Encabezado(
                    nombre = estado.perfil.nombre.split(" ").firstOrNull().orEmpty(),
                    rol = estado.perfil.rol,
                    subtitulo = when {
                        estado.perfil.rol != Rol.Estudiante -> estado.perfil.rol.describirPrivilegios()
                        estado.perfil.asignatura != null -> estado.perfil.asignatura!!.etiqueta
                        else -> "Tu tutor para Trabajo de Título I, II y III."
                    }
                )
            }

            // Avisos masivos del profesor: van arriba para que el estudiante los vea primero
            EntradaEscalonada(i++) {
                SeccionAvisos(avisar = { texto -> scope.launch { snackbar.showSnackbar(texto) } })
            }

            if (!estado.perfil.estaCompleto) {
                EntradaEscalonada(i++) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(R.drawable.ic_persona), contentDescription = null)
                            Text("Completa tu perfil para personalizar la app.", Modifier.weight(1f).padding(horizontal = 12.dp))
                            TextButton(onClick = { irA(Rutas.PERFIL) }) { Text("Ir") }
                        }
                    }
                }
            }

            // Alertas de plazo: aparecen con animacion solo si hay hitos urgentes
            AnimatedVisibility(
                visible = estado.alertas.isNotEmpty(),
                enter = expandVertically() + fadeIn()
            ) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(painterResource(R.drawable.ic_notificacion), contentDescription = null)
                            Text("Atención con tus plazos", style = MaterialTheme.typography.titleMedium)
                        }
                        estado.alertas.forEach { hito ->
                            TextButton(onClick = { abrirHito(hito.id) }) {
                                Text("${hito.titulo}: ${textoPlazo(hito, estado.hoy)}", Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

            EntradaEscalonada(i++) {
                ProgresoAnimado(
                    progreso = estado.resumen.progreso,
                    terminados = estado.resumen.terminados,
                    total = estado.resumen.hitos.size
                )
            }

            estado.resumen.proximoHito?.let { hito ->
                EntradaEscalonada(i++) {
                Card(onClick = { abrirHito(hito.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Próxima entrega", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(hito.titulo, style = MaterialTheme.typography.titleLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            ChipEstado(hito.estado)
                            Text("${hito.fechaLimite.format(formatoFecha)} · ${textoPlazo(hito, estado.hoy)}")
                        }
                        Text("Formato: ${hito.formatoRequerido}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                }
            }

            // Proximas actividades del calendario academico (cache local de Room)
            if (estado.proximosEventos.isNotEmpty()) {
                EntradaEscalonada(i++) {
                Card(onClick = { irA(Rutas.CALENDARIO) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Próximo en el calendario", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        estado.proximosEventos.forEach { e ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Punto(colorDeCategoria(e.categoria), Modifier.size(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(e.titulo, style = MaterialTheme.typography.titleSmall)
                                    Text(rangoEvento(e), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                }
            }

            EntradaEscalonada(i++) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Accesos rápidos", style = MaterialTheme.typography.titleMedium)
                    AccesoRapido("Mis hitos", "Material del profesor y conversación", R.drawable.ic_hito) { irA(Rutas.HITOS) }
                    AccesoRapido("Calendario académico 2026", "Actividades y feriados", R.drawable.ic_calendario) { irA(Rutas.CALENDARIO) }
                    AccesoRapido("Guía metodológica", "Paso a paso de tu tesis", R.drawable.ic_guia) { irA(Rutas.GUIA) }
                    AccesoRapido("Preguntarle al Sargento", "Tu perro guía resuelve tus dudas", R.drawable.ic_ayuda) { irA(Rutas.FAQ) }
                    AccesoRapido("Banco de preguntas", "Buscar una duda frecuente", R.drawable.ic_buscar) { irA(Rutas.FAQ_LISTA) }
                }
            }
        }
    }
    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

/** Encabezado con el fondo verde animado institucional, insignia del rol y saludo. */
@Composable
private fun Encabezado(nombre: String, rol: Rol, subtitulo: String) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))) {
        FondoAnimado(Modifier.matchParentSize())
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(color = Color.White.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                Text(
                    rol.etiqueta, color = Color.White, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Text(
                if (nombre.isBlank()) "¡Bienvenido/a!" else "¡Hola, $nombre!",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Text(subtitulo, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.92f))
        }
    }
}

/** Tarjeta de acceso rapido: icono en un cuadro de color, titulo, detalle y flecha. */
@Composable
private fun AccesoRapido(titulo: String, detalle: String, icono: Int, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(icono), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(detalle, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(
                painterResource(R.drawable.ic_volver), contentDescription = null,
                modifier = Modifier.size(20.dp).rotate(180f)   // "volver" girado = flecha hacia adelante
            )
        }
    }
}
