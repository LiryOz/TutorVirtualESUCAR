package cl.duoc.tutorvirtual

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.data.model.Ajustes
import cl.duoc.tutorvirtual.data.model.Perfil
import cl.duoc.tutorvirtual.ui.TutorVirtualApp
import cl.duoc.tutorvirtual.ui.components.PedirPermisoRedLocal
import cl.duoc.tutorvirtual.ui.screens.auth.AuthNavHost
import cl.duoc.tutorvirtual.ui.theme.TutorVirtualESUCARTheme
import cl.duoc.tutorvirtual.viewmodel.EstadoSesion
import cl.duoc.tutorvirtual.viewmodel.SesionViewModel

/**
 * Punto de entrada. Segun la sesion (token JWT guardado en DataStore):
 *  - Sin sesion → login / registro / recuperar contraseña.
 *  - Con sesion → la app completa. Si el token expira (401), vuelve solo al login.
 */
class MainActivity : ComponentActivity() {
    // Punto de entrada: dibuja la app con Compose
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferencias = (application as TutorApp).contenedor.preferencias
        setContent {
            val tamanoVentana = calculateWindowSizeClass(this)
            val ajustes by preferencias.ajustes.collectAsStateWithLifecycle(initialValue = Ajustes())
            val sesionVm: SesionViewModel = viewModel(factory = SesionViewModel.Factory)
            val sesion by sesionVm.estado.collectAsStateWithLifecycle()

            TutorVirtualESUCARTheme(textoGrande = ajustes.textoGrande) {
                PedirPermisoRedLocal()
                // Transicion suave entre "sin sesion" y "con sesion"
                AnimatedContent(
                    targetState = sesion::class,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "sesion",
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                ) { tipo ->
                    when (tipo) {
                        EstadoSesion.SinSesion::class -> AuthNavHost()
                        EstadoSesion.ConSesion::class -> TutorVirtualApp(
                            anchoVentana = tamanoVentana.widthSizeClass,
                            perfil = (sesion as? EstadoSesion.ConSesion)?.perfil ?: Perfil(),
                            cerrarSesion = sesionVm::cerrarSesion
                        )
                        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    }
                }
            }
        }
    }
}
