package com.cletaeats.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cletaeats.app.ui.theme.Archivo
import com.cletaeats.app.ui.theme.Brand600
import com.cletaeats.app.ui.theme.Brand700
import com.cletaeats.app.ui.theme.Canvas
import com.cletaeats.app.ui.theme.Danger600
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.LineStrong
import com.cletaeats.app.ui.theme.TABULAR_NUMBERS
import com.cletaeats.app.ui.theme.White

// Botones iguales a los de la web (web/src/components/ui/Button.tsx): siempre redondeados,
// texto en semibold y las mismas variantes y tamaños.

enum class ButtonVariant { Primary, Dark, Outline, Ghost, Subtle, Danger }

enum class ButtonSize(val height: Dp, val paddingX: Dp) {
    Sm(32.dp, 12.dp),
    Md(40.dp, 16.dp),
    Lg(48.dp, 24.dp)
}

private data class ButtonColors(val background: Color, val content: Color, val border: Color?)

private fun colorsFor(variant: ButtonVariant) = when (variant) {
    ButtonVariant.Primary -> ButtonColors(Brand600, White, null)
    ButtonVariant.Dark -> ButtonColors(Ink, White, null)
    ButtonVariant.Outline -> ButtonColors(White, Ink, LineStrong)
    ButtonVariant.Ghost -> ButtonColors(Color.Transparent, Ink, null)
    ButtonVariant.Subtle -> ButtonColors(Canvas, Ink, null)
    ButtonVariant.Danger -> ButtonColors(Danger600, White, null)
}

private fun textStyleFor(size: ButtonSize) = TextStyle(
    fontFamily = Archivo,
    fontWeight = FontWeight.SemiBold,
    fontSize = if (size == ButtonSize.Lg) 16.sp else 14.sp,
    fontFeatureSettings = TABULAR_NUMBERS
)

/** Botón con contenido libre (ícono, texto y monto, por ejemplo). */
@Composable
fun CletaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    size: ButtonSize = ButtonSize.Md,
    enabled: Boolean = true,
    loading: Boolean = false,
    contentColor: Color? = null,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    content: @Composable RowScope.() -> Unit
) {
    val colors = colorsFor(variant)
    val active = enabled && !loading
    val color = contentColor ?: colors.content
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .height(size.height)
            .clip(CircleShape)
            .background(colors.background)
            .then(if (colors.border != null) Modifier.border(1.dp, colors.border, CircleShape) else Modifier)
            .clickable(enabled = active, role = Role.Button, onClick = onClick)
            .padding(horizontal = size.paddingX),
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides color, LocalTextStyle provides textStyleFor(size).copy(color = color)) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(16.dp), color = color, strokeWidth = 2.dp)
            }
            content()
        }
    }
}

/** Botón de texto, con ícono opcional a la izquierda (mientras carga, el ícono se cambia por la ruedita). */
@Composable
fun CletaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    size: ButtonSize = ButtonSize.Md,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    contentColor: Color? = null
) {
    CletaButton(onClick, modifier, variant, size, enabled, loading, contentColor) {
        if (icon != null && !loading) Icon(icon, contentDescription = null, modifier = Modifier.size(if (size == ButtonSize.Lg) 20.dp else 16.dp))
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Botón redondo de solo ícono (40 × 40), con su nombre para lectores de pantalla. */
@Composable
fun CletaIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tint: Color = Ink,
    background: Color = Color.Transparent
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Enlace de texto verde subrayado ("Intentar de nuevo", "Otro nombre", "Ver todos"). */
@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, underline: Boolean = true) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.copy(textDecoration = if (underline) TextDecoration.Underline else TextDecoration.None),
        color = Brand700,
        modifier = modifier.clip(MaterialTheme.shapes.extraSmall).clickable(role = Role.Button, onClick = onClick)
    )
}
