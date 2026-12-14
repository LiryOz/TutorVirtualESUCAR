package cl.duoc.tutorvirtual.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import cl.duoc.tutorvirtual.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val formato: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")

/** Campo de solo lectura que abre el calendario al tocarlo (se usa en hitos, tareas y actividades). */
@Composable
fun CampoFecha(
    fecha: LocalDate?,
    error: String?,
    alTocar: () -> Unit,
    modifier: Modifier = Modifier,
    etiqueta: String = "Fecha límite *",
    ayuda: String = "Toca para elegir en el calendario",
    alLimpiar: (() -> Unit)? = null
) {
    Box(modifier) {
        OutlinedTextField(
            value = fecha?.format(formato) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            isError = error != null,
            leadingIcon = { Icon(painterResource(R.drawable.ic_calendario), contentDescription = null) },
            trailingIcon = {
                when {
                    error != null -> Icon(painterResource(R.drawable.ic_error), contentDescription = "Campo con error", tint = MaterialTheme.colorScheme.error)
                    // El botón "quitar" se dibuja encima de la capa táctil (ver más abajo)
                    fecha != null && alLimpiar != null -> Unit
                    fecha != null -> Icon(painterResource(R.drawable.ic_ok), contentDescription = "Campo correcto", tint = MaterialTheme.colorScheme.primary)
                }
            },
            supportingText = { Text(error ?: ayuda) },
            modifier = Modifier.fillMaxWidth()
        )
        // Capa transparente encima para que el campo responda al toque (sin tapar el botón "quitar")
        Box(
            Modifier
                .matchParentSize()
                .clickable(role = Role.Button, onClickLabel = "Elegir fecha", onClick = alTocar)
        )
        if (fecha != null && alLimpiar != null && error == null) {
            Box(Modifier.align(androidx.compose.ui.Alignment.TopEnd).padding(top = 12.dp, end = 4.dp)) {
                IconButton(onClick = alLimpiar) { Icon(painterResource(R.drawable.ic_cerrar), contentDescription = "Quitar fecha") }
            }
        }
    }
}

/** Calendario Material 3 (2.3.1: DatePicker). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorFecha(inicial: LocalDate?, alElegir: (LocalDate) -> Unit, alCerrar: () -> Unit) {
    // El DatePicker trabaja en milisegundos UTC; convertimos desde/hacia LocalDate
    val estadoCalendario = rememberDatePickerState(
        initialSelectedDateMillis = (inicial ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = alCerrar,
        confirmButton = {
            TextButton(onClick = {
                estadoCalendario.selectedDateMillis?.let { ms ->
                    alElegir(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                } ?: alCerrar()
            }) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } }
    ) {
        DatePicker(state = estadoCalendario)
    }
}
