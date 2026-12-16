package cl.duoc.tutorvirtual.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.duoc.tutorvirtual.data.model.CategoriaEvento

/** Un color por tipo de actividad (todos con buen contraste sobre blanco). */
fun colorDeCategoria(c: CategoriaEvento): Color = when (c) {
    CategoriaEvento.ACADEMICO -> Color(0xFF1D7D5F)
    CategoriaEvento.EVALUACION -> Color(0xFFB3261E)
    CategoriaEvento.TRABAJO_TITULO -> Color(0xFF0D47A1)
    CategoriaEvento.DOCENTE -> Color(0xFF6A3E9E)
    CategoriaEvento.PRACTICA -> Color(0xFF8A5A00)
    CategoriaEvento.RECESO -> Color(0xFF546E7A)
}

/** Color de los feriados nacionales (API externa). */
val ColorFeriado = Color(0xFFC2185B)

// Etiqueta de color con el nombre del tipo de actividad
@Composable
fun ChipCategoria(c: CategoriaEvento, modifier: Modifier = Modifier) {
    Surface(color = colorDeCategoria(c), contentColor = Color.White, shape = RoundedCornerShape(50), modifier = modifier) {
        Text(c.etiqueta, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
    }
}

// Puntito de color bajo el dia del calendario
@Composable
fun Punto(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.padding(1.dp).background(color, RoundedCornerShape(50)).padding(3.dp))
}
