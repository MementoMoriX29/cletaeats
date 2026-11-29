package com.cletaeats.app.presentation.components

import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.cletaeats.app.core.network.imageUrl
import com.cletaeats.app.ui.icons.LucidePaths
import com.cletaeats.app.ui.icons.lucideIcon
import com.cletaeats.app.ui.theme.ArchivoWide
import com.cletaeats.app.ui.theme.Brand100
import com.cletaeats.app.ui.theme.Brand600
import com.cletaeats.app.ui.theme.Brand700
import com.cletaeats.app.ui.theme.Brand800
import com.cletaeats.app.ui.theme.Canvas
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.White

// Marca y portadas, dibujadas igual que en la web (web/src/components/brand).

/**
 * La marca: un pin de mapa con una rueda de bicicleta (la "cleta") adentro.
 * Mismo dibujo que la web (web/src/components/brand/Logo.tsx), el ícono de la app y el favicon.
 */
private val BrandPin: ImageVector = ImageVector.Builder(
    name = "CletaEatsPin", defaultWidth = 168.dp, defaultHeight = 236.dp, viewportWidth = 168f, viewportHeight = 236f
).apply {
    addPath(addPathNodes("M84 236C58 204 0 150 0 84A84 84 0 1 1 168 84C168 150 110 204 84 236Z"), fill = SolidColor(Brand600))
    // Aro, cuatro rayos y el buje
    addPath(addPathNodes("M34 84a50 50 0 1 0 100 0a50 50 0 1 0 -100 0Z"), stroke = SolidColor(White), strokeLineWidth = 9.5f)
    addPath(
        addPathNodes("M95.7 95.7L114.2 114.2M72.3 95.7L53.8 114.2M72.3 72.3L53.8 53.8M95.7 72.3L114.2 53.8"),
        stroke = SolidColor(White), strokeLineWidth = 5.2f
    )
    addPath(addPathNodes("M70 84a14 14 0 1 0 28 0a14 14 0 1 0 -28 0Z"), fill = SolidColor(White))
    addPath(addPathNodes("M78.8 84a5.2 5.2 0 1 0 10.4 0a5.2 5.2 0 1 0 -10.4 0Z"), fill = SolidColor(Brand600))
}.build()

/** El pin de la marca; [size] es el alto (el ancho sale de la proporción del pin). */
@Composable
fun WheelMark(modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Image(BrandPin, contentDescription = null, modifier = modifier.size(width = size * (168f / 236f), height = size))
}

/** Logo completo: el pin y "CletaEats" en la letra ancha. */
@Composable
fun Logo(modifier: Modifier = Modifier, markSize: Dp = 32.dp, fontSize: TextUnit = 19.sp, suffix: String? = null) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WheelMark(size = markSize)
        Column {
            // "Cleta" en tinta y "Eats" en verde, como el logo
            Text(
                buildAnnotatedString {
                    append("Cleta")
                    withStyle(SpanStyle(color = Brand600)) { append("Eats") }
                },
                style = TextStyle(fontFamily = ArchivoWide, fontWeight = FontWeight.ExtraBold, fontSize = fontSize, letterSpacing = (-0.025).em),
                color = Ink
            )
            // "REPARTIDORES" debajo, como en la web
            if (suffix != null) {
                Text(
                    suffix.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 0.08.em),
                    color = Brand700
                )
            }
        }
    }
}

/** Círculo con las iniciales de una persona. */
@Composable
fun Avatar(name: String, modifier: Modifier = Modifier, size: Dp = 40.dp, fontSize: TextUnit = 14.sp) {
    Box(modifier.size(size).clip(CircleShape).background(Brand100), contentAlignment = Alignment.Center) {
        Text(initials(name), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = fontSize), color = Brand800)
    }
}

// ── Portadas por categoría (los mismos colores e íconos que la web) ───────────

private data class CoverStyle(val background: Color, val foreground: Color, val paths: List<String>)

private val BY_CATEGORY = mapOf(
    "Comida típica" to CoverStyle(Color(0xFFF2C14E), Color(0xFF704B00), LucidePaths.CookingPot),
    "Pizza" to CoverStyle(Color(0xFFE8684A), Color(0xFF76230E), LucidePaths.Pizza),
    "Sushi" to CoverStyle(Color(0xFF3D7DB3), Color(0xFF14395A), LucidePaths.Fish),
    "Hamburguesas" to CoverStyle(Color(0xFFF08B2C), Color(0xFF663100), LucidePaths.Sandwich),
    "Café y repostería" to CoverStyle(Color(0xFFA0714B), Color(0xFF3B2311), LucidePaths.Coffee),
    "Pollo" to CoverStyle(Color(0xFFD9503F), Color(0xFF5E170E), LucidePaths.Drumstick),
    "Saludable" to CoverStyle(Color(0xFF62AB6B), Color(0xFF1C4A23), LucidePaths.Salad),
    "Mexicana" to CoverStyle(Color(0xFFC4467C), Color(0xFF561433), LucidePaths.Flame),
    "Panadería" to CoverStyle(Color(0xFFDCA65E), Color(0xFF644214), LucidePaths.Croissant),
    "Sopas" to CoverStyle(Color(0xFFE0874F), Color(0xFF5F2D0D), LucidePaths.Soup),
)

private val FALLBACK = listOf(
    Color(0xFF7A9E7E) to Color(0xFF26402A),
    Color(0xFFD98E73) to Color(0xFF5C2A18),
    Color(0xFF8E8CD8) to Color(0xFF2E2C6B),
    Color(0xFFE3B04B) to Color(0xFF5E4410),
)

private fun coverStyle(category: String): CoverStyle = BY_CATEGORY[category] ?: run {
    val (background, foreground) = FALLBACK[category.sumOf { it.code } % FALLBACK.size]
    CoverStyle(background, foreground, LucidePaths.Utensils)
}

/** Color del texto de la portada (las iniciales del restaurante usan este color). */
fun coverForeground(category: String): Color = coverStyle(category).foreground

// Un restaurante cerrado se ve en gris a medias (grayscale-[60%] de la web)
private fun Color.muted(muted: Boolean): Color {
    if (!muted) return this
    val gray = luminance().let { Color(it, it, it, alpha) }
    return lerp(this, gray, 0.6f)
}

private val MUTED_PHOTO = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.4f) })

@Composable
private fun categoryIcon(category: String, strokeWidth: Float): ImageVector =
    remember(category, strokeWidth) { lucideIcon(category, coverStyle(category).paths, strokeWidth) }

/**
 * Portada de un restaurante: su foto, o (si no subió una) el color de su categoría con el ícono
 * grande y recortado, y un "logo" redondo con sus iniciales.
 */
@Composable
fun Cover(
    name: String,
    category: String,
    imagePath: String?,
    modifier: Modifier = Modifier,
    showMonogram: Boolean = true,
    muted: Boolean = false
) {
    val url = imageUrl(imagePath)
    var broken by remember(url) { mutableStateOf(false) }
    if (url != null && !broken) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = if (muted) MUTED_PHOTO else null,
            onError = { broken = true },
            modifier = modifier.background(Line)
        )
        return
    }
    val style = coverStyle(category)
    val foreground = style.foreground.muted(muted)
    val icon = categoryIcon(category, 1.1f)
    BoxWithConstraints(modifier.background(style.background.muted(muted)).clipToBounds()) {
        val iconSize = maxHeight * 1.2f
        Icon(
            icon,
            contentDescription = null,
            tint = foreground.copy(alpha = 0.32f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = maxWidth * 0.06f, y = maxHeight * 0.18f)
                .size(iconSize)
                .rotate(-12f)
        )
        if (showMonogram) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .size(44.dp)
                    .shadow(1.dp, CircleShape)
                    .clip(CircleShape)
                    .background(White),
                contentAlignment = Alignment.Center
            ) {
                Text(initials(name), style = TextStyle(fontFamily = ArchivoWide, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp), color = foreground)
            }
        }
    }
}

/** Foto de un plato (si no tiene, no se dibuja nada). */
@Composable
fun ProductPhoto(imagePath: String?, modifier: Modifier = Modifier, muted: Boolean = false) {
    val url = imageUrl(imagePath) ?: return
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        colorFilter = if (muted) MUTED_PHOTO else null,
        modifier = modifier.background(Canvas)
    )
}

private val CATEGORY_LABEL_WIDTH = 76.dp // 84 dp de la celda menos el relleno

/**
 * Achica la letra lo justo para que ninguna palabra quede partida a la mitad
 * ("Hamburguesas" no se corta en "Hamburgues / as"). Si todas caben, deja el estilo igual.
 */
@Composable
private fun wordsFitStyle(text: String, style: TextStyle, maxWidth: Dp): TextStyle {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(text, style, density) {
        val maxPx = with(density) { maxWidth.toPx() }
        val widest = text.split(' ').filter { it.isNotEmpty() }
            .maxOfOrNull { measurer.measure(it, style, softWrap = false, maxLines = 1).size.width } ?: 0
        if (widest <= maxPx) style else style.copy(fontSize = style.fontSize * (maxPx / widest * 0.97f))
    }
}

/** Categoría del inicio: círculo de color con su ícono y el nombre debajo. */
@Composable
fun CategoryCircle(category: String, selected: Boolean, onClick: () -> Unit) {
    val style = coverStyle(category)
    val icon = categoryIcon(category, 1.75f)
    Column(
        Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Elegida: anillo negro con un espacio blanco, como ring-2 ring-offset-2 de la web
        Box(
            Modifier.size(64.dp).then(if (selected) Modifier.border(2.dp, Ink, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(style.background), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = style.foreground, modifier = Modifier.size(28.dp))
            }
        }
        Text(
            category,
            style = wordsFitStyle(
                category,
                MaterialTheme.typography.bodySmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                maxWidth = CATEGORY_LABEL_WIDTH
            ),
            color = if (selected) Ink else Ink2,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}
