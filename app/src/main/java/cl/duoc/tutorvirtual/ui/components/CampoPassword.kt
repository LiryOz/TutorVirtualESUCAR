package cl.duoc.tutorvirtual.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import cl.duoc.tutorvirtual.R

/** Campo de contraseña con botón para mostrar/ocultar y mensaje de error bajo el campo. */
@Composable
fun CampoPassword(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    error: String?,
    modifier: Modifier = Modifier,
    ayuda: String? = null
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        isError = error != null,
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        leadingIcon = { Icon(painterResource(R.drawable.ic_candado), contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    painterResource(if (visible) R.drawable.ic_ojo_cerrado else R.drawable.ic_ojo),
                    contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña"
                )
            }
        },
        supportingText = {
            AnimatedContent(targetState = error ?: ayuda ?: "", label = "msgPassword") { Text(it) }
        },
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (error != null) error(error) }
    )
}

/** Barra animada que muestra qué tan segura es la contraseña (0 a 3). */
@Composable
fun BarraFortaleza(nivel: Int, modifier: Modifier = Modifier) {
    val progreso by animateFloatAsState(nivel / 3f, label = "fortaleza")
    val color by animateColorAsState(
        when (nivel) {
            0, 1 -> MaterialTheme.colorScheme.error
            2 -> Color(0xFF8A5A00)
            else -> MaterialTheme.colorScheme.primary
        },
        label = "colorFortaleza"
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(
            progress = { progreso },
            color = color,
            modifier = Modifier.fillMaxWidth().height(6.dp)
        )
        Text(
            when (nivel) { 0 -> "Muy débil"; 1 -> "Débil"; 2 -> "Aceptable"; else -> "Segura" },
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}
