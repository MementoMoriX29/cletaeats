package com.cletaeats.app.presentation.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cletaeats.app.CletaEatsApp
import com.cletaeats.app.core.session.SessionManager
import com.cletaeats.app.presentation.components.Logo
import com.cletaeats.app.ui.theme.White
import kotlinx.coroutines.delay

/**
 * Revisa si hay sesión guardada: sin sesión va a ingresar; con sesión, al modo en que se quedó la app
 * (onLoggedIn recibe true si estaba repartiendo).
 */
@Composable
fun SplashScreen(onLoggedIn: (courier: Boolean) -> Unit, onLoggedOut: () -> Unit) {
    val app = LocalContext.current.applicationContext as CletaEatsApp
    val token by app.sessionManager.tokenFlow.collectAsStateWithLifecycle(initialValue = CHECKING)

    LaunchedEffect(token) {
        if (token == CHECKING) return@LaunchedEffect
        delay(400)
        if (token.isNullOrEmpty()) onLoggedOut()
        else onLoggedIn(app.sessionManager.getMode() == SessionManager.MODE_COURIER)
    }

    Box(Modifier.fillMaxSize().background(White), contentAlignment = Alignment.Center) {
        Logo(markSize = 44.dp, fontSize = 28.sp)
    }
}

private const val CHECKING = "CHECKING"
