package com.cletaeats.app.presentation.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cletaeats.app.core.location.GeoPoint
import com.cletaeats.app.core.location.HEREDIA
import com.cletaeats.app.core.utils.UiState
import com.cletaeats.app.data.remote.dto.OrderDto
import com.cletaeats.app.presentation.components.Avatar
import com.cletaeats.app.presentation.components.BackBar
import com.cletaeats.app.presentation.components.Badge
import com.cletaeats.app.presentation.components.ButtonVariant
import com.cletaeats.app.presentation.components.CallButton
import com.cletaeats.app.presentation.components.CletaButton
import com.cletaeats.app.presentation.components.CletaSelect
import com.cletaeats.app.presentation.components.CletaSheet
import com.cletaeats.app.presentation.components.CletaTextArea
import com.cletaeats.app.presentation.components.EmptyState
import com.cletaeats.app.presentation.components.ErrorState
import com.cletaeats.app.presentation.components.Field
import com.cletaeats.app.presentation.components.INCIDENT_REASONS
import com.cletaeats.app.presentation.components.MapMarker
import com.cletaeats.app.presentation.components.MarkerKind
import com.cletaeats.app.presentation.components.OrderProgress
import com.cletaeats.app.presentation.components.OsmMap
import com.cletaeats.app.presentation.components.PageSpinner
import com.cletaeats.app.presentation.components.PriceBreakdown
import com.cletaeats.app.presentation.components.StarInput
import com.cletaeats.app.presentation.components.TextLink
import com.cletaeats.app.presentation.components.Tone
import com.cletaeats.app.presentation.components.clientHeadline
import com.cletaeats.app.presentation.components.clock
import com.cletaeats.app.presentation.components.dateTime
import com.cletaeats.app.presentation.components.firstName
import com.cletaeats.app.presentation.components.isActiveStatus
import com.cletaeats.app.presentation.components.money
import com.cletaeats.app.presentation.components.paymentLabel
import com.cletaeats.app.presentation.components.plural
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.Brand50
import com.cletaeats.app.ui.theme.Canvas
import com.cletaeats.app.ui.theme.Danger600
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.TABULAR_NUMBERS
import com.cletaeats.app.ui.theme.White

// Seguimiento del pedido, igual que la web: estado, hora estimada, mapa con el repartidor y acciones.

@Composable
fun OrderDetailScreen(
    onBack: () -> Unit,
    onOrders: () -> Unit,
    onOpenRestaurant: (Int) -> Unit,
    viewModel: OrderDetailViewModel = viewModel()
) {
    val state by viewModel.order.collectAsStateWithLifecycle()
    val notFound by viewModel.notFound.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val report by viewModel.report.collectAsStateWithLifecycle()
    var cancelling by rememberSaveable { mutableStateOf(false) }
    var reporting by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                DetailEvent.CloseSheet -> {
                    cancelling = false
                    reporting = false
                }
                is DetailEvent.OpenRestaurant -> onOpenRestaurant(event.restaurantId)
            }
        }
    }

    Column(Modifier.fillMaxSize().background(White)) {
        BackBar(onBack)
        when (val current = state) {
            is UiState.Success -> Detail(
                order = current.data,
                onOrders = onOrders,
                busy = busy,
                onRate = viewModel::rate,
                onCancel = { cancelling = true },
                onReport = {
                    viewModel.clearReport()
                    reporting = true
                },
                onOrderAgain = viewModel::orderAgain
            )
            is UiState.Error -> if (notFound) {
                EmptyState(
                    title = "No encontramos este pedido",
                    action = { TextLink("Ver mis pedidos", onOrders) },
                    modifier = Modifier.padding(top = 48.dp)
                )
            } else {
                ErrorState(viewModel::retry, message = current.message)
            }
            else -> PageSpinner()
        }
    }

    val order = (state as? UiState.Success)?.data
    if (cancelling && order != null) {
        CletaSheet(
            title = "¿Cancelar el pedido?",
            onDismiss = { cancelling = false },
            footer = {
                CletaButton("Volver", { cancelling = false }, variant = ButtonVariant.Ghost)
                CletaButton("Cancelar pedido", viewModel::cancel, variant = ButtonVariant.Danger, loading = busy)
            }
        ) {
            Text(
                "El restaurante todavía no lo empezó a preparar." + if (order.payment.method == "card") " Te devolvemos el pago a la tarjeta." else "",
                style = MaterialTheme.typography.bodyLarge,
                color = Ink2
            )
        }
    }
    if (reporting) {
        ReportSheet(report, onSend = viewModel::report, onDismiss = { reporting = false })
    }
}

@Composable
private fun Detail(
    order: OrderDto,
    onOrders: () -> Unit,
    busy: Boolean,
    onRate: (Int, Int, String) -> Unit,
    onCancel: () -> Unit,
    onReport: () -> Unit,
    onOrderAgain: () -> Unit
) {
    val active = isActiveStatus(order.status)
    val (title, detail) = clientHeadline(order)
    val courierLocation = order.courier?.location?.takeIf { active }
    val openIncident = order.incidents?.any { it.status == "open" } == true
    val canReport = order.status != "pending" && !openIncident

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 80.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Mis pedidos", style = MaterialTheme.typography.bodyMedium, color = Ink2, modifier = Modifier.clickable(onClick = onOrders))
            Text(" / Pedido #${order.id}", style = MaterialTheme.typography.bodyMedium, color = Ink2)
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.displaySmall, color = Ink)
        Spacer(Modifier.height(8.dp))
        val eta = order.estimatedArrival?.takeIf { active }?.let { clock(it) }
        Text(
            buildAnnotatedString {
                if (eta != null) {
                    append("Llega aprox. a las ")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Ink)) { append(eta) }
                    // "9:46 p. m." ya termina en punto: no se agrega otro
                    append(if (eta.endsWith(".")) " " else ". ")
                }
                append(detail)
            },
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 28.sp),
            color = Ink2
        )
        if (active) OrderProgress(order.status, Modifier.padding(top = 20.dp))

        Spacer(Modifier.height(32.dp))
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            val markers = buildList {
                if (order.restaurant.lat != null && order.restaurant.lng != null) {
                    add(MapMarker(GeoPoint(order.restaurant.lat, order.restaurant.lng), MarkerKind.Restaurant, order.restaurant.name))
                }
                order.delivery?.let { add(MapMarker(GeoPoint(it.lat, it.lng), MarkerKind.Home, "Tu dirección")) }
                if (courierLocation != null) {
                    add(MapMarker(GeoPoint(courierLocation.lat, courierLocation.lng), MarkerKind.Courier, firstName(order.courier?.name)))
                }
            }
            val mapShape = RoundedCornerShape(16.dp)
            OsmMap(
                center = markers.firstOrNull()?.point ?: HEREDIA,
                markers = markers,
                route = order.status != "picked_up" || courierLocation == null,
                fitToMarkers = true,
                modifier = Modifier.fillMaxWidth().height(288.dp).clip(mapShape).border(1.dp, Line, mapShape)
            )

            val courier = order.courier
            if (courier != null && active) {
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Avatar(courier.name, size = 48.dp, fontSize = 16.sp)
                        Column(Modifier.weight(1f)) {
                            Text(courier.name, style = MaterialTheme.typography.titleSmall, color = Ink)
                            courier.vehicle?.let { vehicle ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Lucide.Bike, contentDescription = null, tint = Ink2, modifier = Modifier.size(16.dp))
                                    Text("En $vehicle", style = MaterialTheme.typography.bodyMedium, color = Ink2)
                                }
                            }
                        }
                        CallButton(courier.phone, firstName(courier.name) ?: courier.name)
                    }
                }
            }

            if (order.status == "delivered" && order.rating == null) RatingCard(order, busy, onRate)
            order.rating?.let { rating ->
                Text(
                    "Calificaste con ${plural(rating.courierStars, "estrella", "estrellas")} al repartidor y ${rating.restaurantStars} al restaurante.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink2,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Canvas).padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            order.incidents?.forEach { incident ->
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            INCIDENT_REASONS.firstOrNull { it.first == incident.reason }?.second ?: incident.reason,
                            style = MaterialTheme.typography.titleSmall,
                            color = Ink,
                            modifier = Modifier.weight(1f)
                        )
                        if (incident.status == "open") Badge("En revisión", tone = Tone.Warning) else Badge("Resuelto", tone = Tone.Brand)
                    }
                    Text(incident.description, style = MaterialTheme.typography.bodyMedium, color = Ink2, modifier = Modifier.padding(top = 4.dp))
                    incident.resolution?.let { resolution ->
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("Respuesta de soporte:") }
                                append(" $resolution")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ink,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            Summary(order, active)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (order.status == "pending") CletaButton("Cancelar pedido", onCancel, variant = ButtonVariant.Outline, modifier = Modifier.fillMaxWidth())
                if (canReport) CletaButton("Reportar un problema", onReport, variant = ButtonVariant.Ghost, icon = Lucide.MessageCircleWarning, modifier = Modifier.fillMaxWidth())
                if (!active) CletaButton("Pedir de nuevo", onOrderAgain, variant = ButtonVariant.Dark, icon = Lucide.RotateCcw, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Recuadro con borde (rounded-2xl ring-1 de la web). */
@Composable
private fun Card(padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, Line, shape).padding(padding), content = content)
}

@Composable
private fun RatingCard(order: OrderDto, busy: Boolean, onRate: (Int, Int, String) -> Unit) {
    var courierStars by rememberSaveable { mutableIntStateOf(0) }
    var restaurantStars by rememberSaveable { mutableIntStateOf(0) }
    var comment by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand50).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("¿Qué tal estuvo todo?", style = MaterialTheme.typography.titleMedium, color = Ink)
        Column {
            Text(firstName(order.courier?.name) ?: "El repartidor", style = MaterialTheme.typography.labelLarge, color = Ink)
            StarInput(courierStars, { courierStars = it }, "Calificación del repartidor")
        }
        Column {
            Text(order.restaurant.name, style = MaterialTheme.typography.labelLarge, color = Ink)
            StarInput(restaurantStars, { restaurantStars = it }, "Calificación del restaurante")
        }
        CletaTextArea(comment, { comment = it }, placeholder = "Contanos algo más (opcional)", rows = 2, maxLength = 300)
        CletaButton(
            "Enviar calificación",
            { onRate(courierStars, restaurantStars, comment) },
            enabled = courierStars > 0 && restaurantStars > 0,
            loading = busy
        )
    }
}

@Composable
private fun Summary(order: OrderDto, active: Boolean) {
    Card(padding = 20.dp) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Lucide.Store, contentDescription = null, tint = Ink2, modifier = Modifier.size(16.dp))
                    Text(order.restaurant.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Ink)
                }
                Text(dateTime(order.createdAt), style = MaterialTheme.typography.bodyMedium, color = Ink2, modifier = Modifier.padding(top = 2.dp))
            }
            if (active) CallButton(order.restaurant.phone, order.restaurant.name)
        }
        HorizontalDivider(color = Line, modifier = Modifier.padding(top = 16.dp, bottom = 16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            order.items.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("${item.quantity}×") }
                            append(" ${item.name}")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Text(money(item.lineTotal), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMBERS), color = Ink2)
                }
            }
        }
        HorizontalDivider(color = Line, modifier = Modifier.padding(top = 16.dp, bottom = 16.dp))
        val pricing = order.pricing
        PriceBreakdown(pricing.subtotal, pricing.deliveryFee, pricing.serviceFee, pricing.tip, pricing.total, pricing.ivaIncluded)
        HorizontalDivider(color = Line, modifier = Modifier.padding(top = 16.dp, bottom = 16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DetailItem("Pago", buildString {
                append(paymentLabel(order.payment))
                if (order.payment.status == "refunded") append(" (reembolsado)")
                order.payment.cashChangeFor?.takeIf { order.payment.method == "cash" }?.let { append(", pagás con ${money(it)}") }
            })
            order.delivery?.let { delivery ->
                DetailItem("Entrega", delivery.line + (delivery.details?.takeIf { it.isNotBlank() }?.let { ". $it" } ?: ""))
            }
            order.notes?.takeIf { it.isNotBlank() }?.let { DetailItem("Instrucciones", it) }
        }
    }
}

@Composable
private fun DetailItem(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge, color = Ink)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = Ink2)
    }
}

@Composable
private fun ReportSheet(state: ReportState, onSend: (String, String) -> Unit, onDismiss: () -> Unit) {
    var reason by rememberSaveable { mutableStateOf("late") }
    var description by rememberSaveable { mutableStateOf("") }
    CletaSheet(
        title = "Reportar un problema",
        onDismiss = onDismiss,
        footer = {
            CletaButton("Cancelar", onDismiss, variant = ButtonVariant.Ghost)
            CletaButton("Enviar reporte", { onSend(reason, description) }, loading = state.sending)
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Field("¿Qué pasó?") {
                CletaSelect(reason, INCIDENT_REASONS, { reason = it })
            }
            Field("Contanos los detalles", error = state.fields["description"]) { isError ->
                CletaTextArea(description, { description = it }, isError = isError, rows = 4, maxLength = 500)
            }
            if (state.error != null && state.fields["description"] == null) {
                Text(state.error, style = MaterialTheme.typography.bodyMedium, color = Danger600)
            }
        }
    }
}
