package com.cletaeats.app.presentation.components

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.Accent100
import com.cletaeats.app.ui.theme.Accent400
import com.cletaeats.app.ui.theme.Accent700
import com.cletaeats.app.ui.theme.Brand200
import com.cletaeats.app.ui.theme.Brand50
import com.cletaeats.app.ui.theme.Brand500
import com.cletaeats.app.ui.theme.Brand600
import com.cletaeats.app.ui.theme.Brand700
import com.cletaeats.app.ui.theme.Canvas
import com.cletaeats.app.ui.theme.Danger50
import com.cletaeats.app.ui.theme.Danger600
import com.cletaeats.app.ui.theme.Danger700
import com.cletaeats.app.ui.theme.Info50
import com.cletaeats.app.ui.theme.Info600
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.Warning50
import com.cletaeats.app.ui.theme.Warning600
import com.cletaeats.app.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// ── Etiquetas (Badge de la web) ───────────────────────────────────────────────

enum class Tone { Neutral, Brand, Accent, Danger, Warning, Info, Dark }

private data class ToneColors(val background: Color, val content: Color, val ring: Color)

private fun toneColors(tone: Tone) = when (tone) {
    Tone.Neutral -> ToneColors(Canvas, Ink2, Line)
    Tone.Brand -> ToneColors(Brand50, Brand700, Brand200)
    Tone.Accent -> ToneColors(Accent100, Accent700, Accent400.copy(alpha = 0.4f))
    Tone.Danger -> ToneColors(Danger50, Danger700, Danger600.copy(alpha = 0.2f))
    Tone.Warning -> ToneColors(Warning50, Warning600, Warning600.copy(alpha = 0.2f))
    Tone.Info -> ToneColors(Info50, Info600, Info600.copy(alpha = 0.2f))
    Tone.Dark -> ToneColors(Ink, White, Ink)
}

@Composable
fun Badge(text: String, modifier: Modifier = Modifier, tone: Tone = Tone.Neutral) {
    val colors = toneColors(tone)
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = colors.content,
        maxLines = 1,
        modifier = modifier
            .clip(CircleShape)
            .background(colors.background)
            .border(1.dp, colors.ring, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

// ── Avisos dentro de la página (error del formulario, notas de la demo) ───────

enum class NoticeTone { Danger, Accent, Neutral }

@Composable
fun Notice(text: String, modifier: Modifier = Modifier, tone: NoticeTone = NoticeTone.Danger) {
    Notice(modifier, tone) { color -> Text(text, style = MaterialTheme.typography.bodyMedium, color = color) }
}

@Composable
fun Notice(modifier: Modifier = Modifier, tone: NoticeTone = NoticeTone.Danger, content: @Composable (Color) -> Unit) {
    val (background, color) = when (tone) {
        NoticeTone.Danger -> Danger50 to Danger700
        NoticeTone.Accent -> Accent100 to Accent700
        NoticeTone.Neutral -> Canvas to Ink2
    }
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) { content(color) }
}

// ── Estados de una pantalla ───────────────────────────────────────────────────

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    body: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (icon != null) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(White).border(1.dp, Line, CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = null, tint = Ink2, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.height(16.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, color = Ink, textAlign = TextAlign.Center)
        if (body != null) {
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge, color = Ink2, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 384.dp))
        }
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            action()
        }
    }
}

@Composable
fun ErrorState(onRetry: (() -> Unit)?, modifier: Modifier = Modifier, message: String = "No se pudo cargar la información.") {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = Ink2, textAlign = TextAlign.Center)
        if (onRetry != null) {
            Spacer(Modifier.height(12.dp))
            TextLink("Intentar de nuevo", onRetry)
        }
    }
}

@Composable
fun PageSpinner(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().heightIn(min = 320.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(28.dp), color = Brand600, strokeWidth = 3.dp)
    }
}

/** Bloque gris que late mientras carga (Skeleton de la web). */
@Composable
fun Skeleton(modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "skeleton")
    val alpha by pulse.animateFloat(0.45f, 0.8f, infiniteRepeatable(tween(1000), RepeatMode.Reverse), label = "alpha")
    Box(modifier.clip(RoundedCornerShape(8.dp)).background(Line.copy(alpha = alpha)))
}

@Composable
fun NoConnectionBanner(isConnected: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = !isConnected, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        // Va arriba de todo, en todas las pantallas: el fondo amarillo también cubre la barra de estado
        Row(
            modifier.fillMaxWidth().background(Warning50).statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            Icon(Lucide.WifiOff, contentDescription = null, tint = Warning600, modifier = Modifier.size(16.dp))
            Text("Sin conexión a internet", style = MaterialTheme.typography.labelLarge, color = Warning600)
        }
    }
}

// ── Avisos flotantes (los toasts de la web: arriba, oscuros, con un ícono) ─────

object Toasts {
    enum class Kind { Success, Error, Plain }
    /** [actionLabel] + [onAction]: un botón dentro del aviso, por ejemplo "Deshacer". */
    data class Toast(
        val id: Long,
        val message: String,
        val kind: Kind,
        val durationMs: Long,
        val actionLabel: String? = null,
        val onAction: (() -> Unit)? = null
    )

    private val _current = MutableStateFlow<Toast?>(null)
    val current: StateFlow<Toast?> = _current.asStateFlow()
    private var nextId = 0L

    fun success(message: String, durationMs: Long = 3500) = show(message, Kind.Success, durationMs)
    fun error(message: String, durationMs: Long = 3500) = show(message, Kind.Error, durationMs)
    fun plain(message: String, durationMs: Long = 3500) = show(message, Kind.Plain, durationMs)

    /** Aviso con un botón ("Borraste «Casa» · Deshacer"). Dura más para dar tiempo de tocarlo. */
    fun withAction(message: String, actionLabel: String, durationMs: Long = 6000, onAction: () -> Unit) {
        _current.value = Toast(++nextId, message, Kind.Plain, durationMs, actionLabel, onAction)
    }

    private fun show(message: String, kind: Kind, durationMs: Long) {
        _current.value = Toast(++nextId, message, kind, durationMs)
    }

    fun dismiss(id: Long) {
        if (_current.value?.id == id) _current.value = null
    }
}

@Composable
fun ToastHost(modifier: Modifier = Modifier) {
    val toast by Toasts.current.collectAsState()
    // El último aviso se sigue dibujando mientras sale con la animación
    var last by remember { mutableStateOf<Toasts.Toast?>(null) }
    val shown = toast ?: last
    SideEffect { if (toast != null) last = toast }
    LaunchedEffect(toast?.id) {
        val current = toast ?: return@LaunchedEffect
        delay(current.durationMs)
        Toasts.dismiss(current.id)
    }
    Box(modifier.fillMaxWidth().statusBarsPadding().padding(top = 12.dp, start = 16.dp, end = 16.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = toast != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            shown?.let { current ->
                Row(
                    Modifier
                        .widthIn(max = 420.dp)
                        .shadow(8.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(Ink)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (current.kind) {
                        Toasts.Kind.Success -> ToastIcon(Lucide.Check, Brand500)
                        Toasts.Kind.Error -> ToastIcon(Lucide.X, Danger600)
                        Toasts.Kind.Plain -> Unit
                    }
                    Text(current.message, style = MaterialTheme.typography.labelLarge, color = White, modifier = Modifier.weight(1f, fill = false))
                    if (current.actionLabel != null && current.onAction != null) {
                        Text(
                            current.actionLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Accent400,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(role = Role.Button) {
                                    Toasts.dismiss(current.id)
                                    current.onAction.invoke()
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToastIcon(icon: ImageVector, color: Color) {
    Box(Modifier.size(20.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = White, modifier = Modifier.size(12.dp))
    }
}
