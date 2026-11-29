package com.cletaeats.app.presentation.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.cletaeats.app.BuildConfig
import com.cletaeats.app.data.local.entities.CartItemEntity
import com.cletaeats.app.data.remote.dto.OrderDto
import com.cletaeats.app.data.remote.dto.OrderPaymentDto
import com.cletaeats.app.data.repository.CartRepository
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.icons.LucidePaths
import com.cletaeats.app.ui.icons.lucideIcon
import com.cletaeats.app.ui.theme.Accent400
import com.cletaeats.app.ui.theme.Brand600
import com.cletaeats.app.ui.theme.Brand700
import com.cletaeats.app.ui.theme.Canvas
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Ink3
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.LineStrong
import com.cletaeats.app.ui.theme.TABULAR_NUMBERS
import java.util.Locale

// Piezas de los pedidos con los mismos textos que la web (web/src/components/order).

// ── Estado del pedido ─────────────────────────────────────────────────────────

private val STATUS = mapOf(
    "pending" to ("Por confirmar" to Tone.Warning),
    "accepted" to ("En preparación" to Tone.Info),
    "ready" to ("Listo para retirar" to Tone.Accent),
    "picked_up" to ("En camino" to Tone.Brand),
    "delivered" to ("Entregado" to Tone.Neutral),
    "cancelled" to ("Cancelado" to Tone.Danger),
)

fun statusLabel(status: String): String = STATUS[status]?.first ?: status

fun isActiveStatus(status: String) = status in setOf("pending", "accepted", "ready", "picked_up")

@Composable
fun StatusBadge(status: String, modifier: Modifier = Modifier) {
    val (label, tone) = STATUS[status] ?: (status to Tone.Neutral)
    Badge(label, modifier, tone)
}

private val CANCELLED_BY = mapOf(
    "client" to "Cancelaste el pedido",
    "restaurant" to "El restaurante no pudo preparar el pedido",
    "admin" to "Soporte canceló el pedido",
    "system" to "El restaurante no confirmó a tiempo"
)

/** Título grande del seguimiento y la línea de detalle. */
fun clientHeadline(order: OrderDto): Pair<String, String> {
    val courier = firstName(order.courier?.name)
    return when (order.status) {
        "pending" -> "Esperando que el restaurante confirme" to "Suele tardar uno o dos minutos."
        "accepted" -> "Preparando tu pedido" to (courier?.let { "$it lo va a recoger." } ?: "Estamos buscando un repartidor cerca.")
        "ready" -> "Tu pedido está listo" to (courier?.let { "$it va camino al restaurante." } ?: "Estamos buscando un repartidor cerca.")
        "picked_up" -> "Tu pedido va en camino" to "${courier ?: "El repartidor"} ya lo recogió."
        "delivered" -> "Pedido entregado" to "¡Buen provecho!"
        "cancelled" -> (CANCELLED_BY[order.cancelledBy] ?: "Pedido cancelado") to
            (if (order.payment.status == "refunded") "Te devolvimos el pago." else order.cancelReason ?: "")
        else -> statusLabel(order.status) to ""
    }
}

private val BRANDS = mapOf("visa" to "Visa", "mastercard" to "Mastercard", "amex" to "American Express")

fun paymentLabel(payment: OrderPaymentDto): String = when (payment.method) {
    "card" -> "${BRANDS[payment.cardBrand] ?: "Tarjeta"} terminada en ${payment.cardLast4 ?: "····"}"
    "sinpe" -> "SINPE Móvil"
    else -> "Efectivo"
}

val INCIDENT_REASONS = listOf(
    "late" to "Llegó tarde",
    "missing_items" to "Faltaron productos",
    "wrong_order" to "Me llegó otro pedido",
    "damaged" to "Llegó en mal estado",
    "courier_behavior" to "Trato del repartidor",
    "other" to "Otro problema"
)

// ── Barra de progreso en cuatro tramos (el tramo en curso se anima) ───────────

// Cada tramo nombra lo que pasa mientras se llena: con el pedido sin aceptar, el primero es "Confirmando"
private val STEPS = listOf("Confirmando", "Preparando", "Retirando", "En camino")
private val CURRENT_STEP = mapOf("pending" to 0, "accepted" to 1, "ready" to 2, "picked_up" to 3, "delivered" to 4)

@Composable
fun OrderProgress(status: String, modifier: Modifier = Modifier) {
    val current = CURRENT_STEP[status] ?: return
    val transition = rememberInfiniteTransition(label = "progress")
    val shift by transition.animateFloat(-1f, 2.5f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "shift")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            STEPS.forEachIndexed { index, _ ->
                BoxWithConstraints(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(Line)) {
                    when {
                        index < current -> Box(Modifier.fillMaxSize().background(Brand600))
                        index == current -> Box(
                            Modifier
                                .fillMaxHeight()
                                .width(maxWidth * 0.4f)
                                .offset(x = maxWidth * 0.4f * shift)
                                .clip(CircleShape)
                                .background(Brand600)
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            STEPS.forEachIndexed { index, step ->
                Text(
                    step,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (index <= current) FontWeight.SemiBold else FontWeight.Normal),
                    color = if (index <= current) Ink else Ink3,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ── Desglose del total ────────────────────────────────────────────────────────

@Composable
fun PriceBreakdown(
    subtotal: Int,
    deliveryFee: Int,
    serviceFee: Int,
    tip: Int,
    total: Int,
    ivaIncluded: Int,
    modifier: Modifier = Modifier,
    isHoliday: Boolean = false,
    distanceKm: Double? = null
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PriceRow("Productos", subtotal)
        PriceLine(
            buildAnnotatedString {
                append("Envío")
                if (distanceKm != null) withStyle(SpanStyle(color = Ink3)) { append(" (${kmNumber(distanceKm)} km${if (isHoliday) ", feriado" else ""})") }
            },
            deliveryFee
        )
        PriceRow("Tarifa de servicio", serviceFee)
        if (tip > 0) PriceRow("Propina para el repartidor", tip)
        HorizontalDivider(color = Line, modifier = Modifier.padding(top = 2.dp, bottom = 2.dp))
        PriceRow("Total", total, strong = true)
        Text(
            "Incluye IVA de ${money(ivaIncluded)}",
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMBERS),
            color = Ink3,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PriceRow(label: String, value: Int, strong: Boolean = false) =
    PriceLine(buildAnnotatedString { append(label) }, value, strong)

@Composable
private fun PriceLine(label: AnnotatedString, value: Int, strong: Boolean = false) {
    val style = if (strong) MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium
    val color = if (strong) Ink else Ink2
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(label, style = style, color = color, modifier = Modifier.weight(1f))
        Text(money(value), style = style.copy(fontFeatureSettings = TABULAR_NUMBERS), color = color)
    }
}

// ── Calificaciones ────────────────────────────────────────────────────────────

/** La estrella rellena (Lucide "star" con relleno, como fill-accent-400 en la web). */
private val StarFilled: ImageVector by lazy {
    ImageVector.Builder("StarFilled", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = addPathNodes(LucidePaths.Star.first()),
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }.build()
}

/** "4.6 (42)" con estrella. Sin calificaciones todavía: "Nuevo". */
@Composable
fun RatingLabel(average: Double, count: Int, modifier: Modifier = Modifier) {
    if (count == 0) {
        Text("Nuevo", style = MaterialTheme.typography.labelLarge, color = Brand700, modifier = modifier)
        return
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(StarFilled, contentDescription = null, tint = Accent400, modifier = Modifier.size(14.dp))
        Text(String.format(Locale.US, "%.1f", average), style = MaterialTheme.typography.labelLarge, color = Ink)
        Text("($count)", style = MaterialTheme.typography.bodyMedium, color = Ink3)
    }
}

/** Cinco estrellas para calificar. */
@Composable
fun StarInput(value: Int, onChange: (Int) -> Unit, label: String, modifier: Modifier = Modifier) {
    val outline = remember { lucideIcon("StarOutline", LucidePaths.Star, 1.5f) }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..5).forEach { stars ->
            val filled = stars <= value
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.RadioButton, onClickLabel = "$label: ${plural(stars, "estrella", "estrellas")}") { onChange(stars) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (filled) StarFilled else outline,
                    contentDescription = plural(stars, "estrella", "estrellas"),
                    tint = if (filled) Accent400 else LineStrong,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

// ── Carrito ───────────────────────────────────────────────────────────────────

/** Cantidad con − y +; con 1 el botón de la izquierda es el basurero (quita el producto). */
@Composable
fun QuantityStepper(quantity: Int, name: String, onChange: (Int) -> Unit) {
    Row(Modifier.clip(CircleShape).background(Canvas), verticalAlignment = Alignment.CenterVertically) {
        CletaIconButton(
            icon = if (quantity == 1) Lucide.Trash2 else Lucide.Minus,
            label = if (quantity == 1) "Quitar $name" else "Uno menos de $name",
            onClick = { onChange(quantity - 1) },
            size = 32.dp,
            iconSize = 16.dp
        )
        Text(
            "$quantity",
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR_NUMBERS),
            textAlign = TextAlign.Center,
            modifier = Modifier.width(24.dp)
        )
        CletaIconButton(
            icon = Lucide.Plus,
            label = "Uno más de $name",
            onClick = { onChange(quantity + 1) },
            enabled = quantity < CartRepository.MAX_PER_PRODUCT,
            size = 32.dp,
            iconSize = 16.dp
        )
    }
}

/** Productos del carrito con su cantidad. */
@Composable
fun CartLines(items: List<CartItemEntity>, onQuantity: (productId: Int, quantity: Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = Line)
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(money(item.unitPrice * item.quantity), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMBERS), color = Ink2)
                }
                QuantityStepper(item.quantity, item.name) { onQuantity(item.productId, it) }
            }
        }
    }
}

// ── Llamar (en la demo las llamadas están desactivadas, como en la web) ───────

@Composable
fun CallButton(phone: String?, who: String) {
    if (phone.isNullOrBlank()) return
    val context = LocalContext.current
    CletaButton(
        text = "Llamar",
        icon = Lucide.Phone,
        variant = ButtonVariant.Outline,
        size = ButtonSize.Sm,
        onClick = {
            if (BuildConfig.DEMO) Toasts.plain("En la demo las llamadas están desactivadas ($who: $phone)")
            else context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.filter(Char::isDigit)}")))
        }
    )
}
