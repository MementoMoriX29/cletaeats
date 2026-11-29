package com.cletaeats.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cletaeats.app.core.navigation.CletaEatsNavGraph
import com.cletaeats.app.core.utils.ConnectivityObserver
import com.cletaeats.app.presentation.components.NoConnectionBanner
import com.cletaeats.app.presentation.components.ToastHost
import com.cletaeats.app.ui.theme.CletaEatsTheme
import com.cletaeats.app.ui.theme.White
import kotlinx.coroutines.flow.map

/** Ancho máximo del contenido: en horizontal o en tablet no se estira de lado a lado (como el contenedor de la web). */
private val MAX_CONTENT_WIDTH = 720.dp

/**
 * Punto de entrada único de la app (Single Activity Architecture).
 * Toda la UI se gestiona mediante Navigation Compose dentro del NavHost.
 * Esto es consistente con la filosofía de Jetpack Compose: una sola Activity,
 * múltiples Composables en lugar de múltiples Activities/Fragments.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Barras del sistema con íconos oscuros: la app usa fondo claro siempre
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        val connectivity = (application as CletaEatsApp).connectivityObserver
        setContent {
            CletaEatsTheme {
                val onlineFlow = remember { connectivity.connectivityStatus.map { it == ConnectivityObserver.Status.Available } }
                val online by onlineFlow.collectAsStateWithLifecycle(initialValue = true)
                Surface(modifier = Modifier.fillMaxSize(), color = White) {
                    Box(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize()) {
                            // "Sin conexión a internet" arriba de cualquier pantalla. Mientras se ve, la franja
                            // ocupa la barra de estado y las pantallas no le vuelven a dejar espacio.
                            NoConnectionBanner(isConnected = online)
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .then(if (online) Modifier else Modifier.consumeWindowInsets(WindowInsets.statusBars))
                                    // En horizontal, el hueco de la cámara no tapa el contenido
                                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                                    .background(White),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxHeight()) {
                                    // NavGraph maneja toda la navegación y el ciclo de sesión
                                    CletaEatsNavGraph()
                                }
                            }
                        }
                        // Avisos flotantes arriba, encima de cualquier pantalla (como los de la web)
                        ToastHost()
                    }
                }
            }
        }
    }
}
