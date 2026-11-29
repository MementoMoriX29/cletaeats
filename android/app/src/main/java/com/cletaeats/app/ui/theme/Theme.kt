package com.cletaeats.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Tema claro con los colores de la web, para que la app y el sitio se vean como el mismo producto
private val LightColorScheme = lightColorScheme(
    primary = Brand600,
    onPrimary = White,
    primaryContainer = Brand50,
    onPrimaryContainer = Brand800,
    secondary = Ink,
    onSecondary = White,
    background = White,
    onBackground = Ink,
    surface = White,
    onSurface = Ink,
    surfaceVariant = Canvas,
    onSurfaceVariant = Ink2,
    surfaceContainerLowest = White,
    surfaceContainerLow = White,
    surfaceContainer = White,
    surfaceContainerHigh = White,
    surfaceContainerHighest = Canvas,
    outline = LineStrong,
    outlineVariant = Line,
    error = Danger600,
    onError = White,
    scrim = Ink
)

@Composable
fun CletaEatsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = CletaEatsTypography,
        content = content
    )
}
