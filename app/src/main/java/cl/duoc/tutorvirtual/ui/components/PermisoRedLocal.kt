package cl.duoc.tutorvirtual.ui.components

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

private const val PERMISO_RED_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK"

/**
 * Desde Android 17 (API 37) una app necesita permiso para conectarse a otros equipos
 * de la red WiFi (como el notebook con el backend). Se pide una vez al abrir la app.
 * En versiones anteriores de Android no hace falta.
 */
@Composable
fun PedirPermisoRedLocal() {
    if (Build.VERSION.SDK_INT < 37) return
    val context = LocalContext.current
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, PERMISO_RED_LOCAL) != PackageManager.PERMISSION_GRANTED) {
            lanzador.launch(PERMISO_RED_LOCAL)
        }
    }
}
