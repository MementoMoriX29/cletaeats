package com.cletaeats.app.presentation.courier

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cletaeats.app.BuildConfig
import com.cletaeats.app.CletaEatsApp
import com.cletaeats.app.core.location.GeoPoint
import com.cletaeats.app.core.location.hasLocationPermission
import com.cletaeats.app.core.session.SessionManager
import com.cletaeats.app.core.utils.UiState
import com.cletaeats.app.data.remote.dto.CourierAccountDto
import com.cletaeats.app.data.remote.dto.CourierDashboardDto
import com.cletaeats.app.data.remote.dto.CourierHistoryItemDto
import com.cletaeats.app.data.remote.dto.CourierOrderDto
import com.cletaeats.app.data.remote.dto.OfferDto
import com.cletaeats.app.presentation.components.BackBar
import com.cletaeats.app.presentation.components.Badge
import com.cletaeats.app.presentation.components.ButtonSize
import com.cletaeats.app.presentation.components.ButtonVariant
import com.cletaeats.app.presentation.components.CallButton
import com.cletaeats.app.presentation.components.ChoicePill
import com.cletaeats.app.presentation.components.CletaButton
import com.cletaeats.app.presentation.components.CletaIconButton
import com.cletaeats.app.presentation.components.CletaInput
import com.cletaeats.app.presentation.components.CletaSheet
import com.cletaeats.app.presentation.components.EmptyState
import com.cletaeats.app.presentation.components.ErrorState
import com.cletaeats.app.presentation.components.Field
import com.cletaeats.app.presentation.components.Logo
import com.cletaeats.app.presentation.components.MapMarker
import com.cletaeats.app.presentation.components.MarkerKind
import com.cletaeats.app.presentation.components.Notice
import com.cletaeats.app.presentation.components.NoticeTone
import com.cletaeats.app.presentation.components.OsmMap
import com.cletaeats.app.presentation.components.PageSpinner
import com.cletaeats.app.presentation.components.PageTitle
import com.cletaeats.app.presentation.components.SectionTitle
import com.cletaeats.app.presentation.components.Tone
import com.cletaeats.app.presentation.components.clock
import com.cletaeats.app.presentation.components.dateTime
import com.cletaeats.app.presentation.components.firstName
import com.cletaeats.app.presentation.components.km
import com.cletaeats.app.presentation.components.money
import com.cletaeats.app.presentation.components.plural
import com.cletaeats.app.presentation.profile.PasswordForm
import com.cletaeats.app.presentation.profile.PersonalDataForm
import com.cletaeats.app.presentation.profile.ProfileViewModel
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.Accent100
import com.cletaeats.app.ui.theme.Accent400
import com.cletaeats.app.ui.theme.Accent700
import com.cletaeats.app.ui.theme.ArchivoWide
import com.cletaeats.app.ui.theme.Brand50
import com.cletaeats.app.ui.theme.Brand600
import com.cletaeats.app.ui.theme.Brand700
import com.cletaeats.app.ui.theme.Canvas
import com.cletaeats.app.ui.theme.Danger600
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Ink3
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.White
import java.time.Instant
import kotlinx.coroutines.launch

// Modo repartidor, con el mismo diseño y los mismos textos que la web (web/src/pages/courier).
// Es la misma cuenta con la que se pide comida: desde el encabezado se vuelve a "Pedir comida".

enum class CourierTab(val label: String, val icon: ImageVector) {
    HOME("Inicio", Lucide.House),
    EARNINGS("Ganancias", Lucide.Wallet),
    ACCOUNT("Cuenta", Lucide.UserRound)
}

private val CardShape = RoundedCornerShape(16.dp)
private val Money = TextStyle(fontFamily = ArchivoWide, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)

private fun Modifier.card(background: Color = White) =
    clip(CardShape).background(background).border(1.dp, if (background == White) Line else background, CardShape)

// ── Marco: encabezado con "Pedir comida" y las pestañas de abajo ──────────────────

@Composable
private fun CourierShell(
    tab: CourierTab?,
    onTab: (CourierTab) -> Unit,
    onOrderFood: () -> Unit,
    onLogout: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        topBar = {
            Column(Modifier.background(White).statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().height(56.dp).padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Logo(Modifier.weight(1f), markSize = 30.dp, fontSize = 17.sp, suffix = "Repartidores")
                    CletaButton("Pedir comida", onOrderFood, variant = ButtonVariant.Ghost, size = ButtonSize.Sm, icon = Lucide.ShoppingBag)
                    CletaIconButton(Lucide.LogOut, "Cerrar sesión", onLogout)
                }
                HorizontalDivider(color = Line)
            }
        },
        // Las pestañas aparecen cuando soporte ya aprobó al repartidor
        bottomBar = { if (tab != null) CourierBottomBar(tab, onTab) },
        containerColor = Canvas
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
private fun CourierBottomBar(current: CourierTab, onSelect: (CourierTab) -> Unit) {
    Column {
        HorizontalDivider(color = Line)
        NavigationBar(containerColor = White, tonalElevation = 0.dp) {
            CourierTab.entries.forEach { tab ->
                NavigationBarItem(
                    selected = tab == current,
                    onClick = { if (tab != current) onSelect(tab) },
                    icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(22.dp)) },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Brand700,
                        selectedTextColor = Brand700,
                        indicatorColor = Brand50,
                        unselectedIconColor = Ink2,
                        unselectedTextColor = Ink2
                    )
                )
            }
        }
    }
}

/** "Pedir comida": la app vuelve al modo cliente y se queda ahí la próxima vez que se abra. */
@Composable
private fun rememberOrderFood(onOrderFood: () -> Unit): () -> Unit {
    val app = LocalContext.current.applicationContext as CletaEatsApp
    val scope = rememberCoroutineScope()
    return {
        scope.launch {
            app.sessionManager.setMode(SessionManager.MODE_CLIENT)
            onOrderFood()
        }
    }
}

// ── Inicio ────────────────────────────────────────────────────────────────────

@Composable
fun CourierHomeScreen(
    onTab: (CourierTab) -> Unit,
    onOrderFood: () -> Unit,
    onLogout: () -> Unit,
    onApply: () -> Unit,
    viewModel: CourierHomeViewModel = viewModel()
) {
    val context = LocalContext.current
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val offers by viewModel.offers.collectAsStateWithLifecycle()
    val toggling by viewModel.toggling.collectAsStateWithLifecycle()
    val claiming by viewModel.claiming.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val gps by viewModel.gps.collectAsStateWithLifecycle()
    val position by viewModel.position.collectAsStateWithLifecycle()
    val simulating by viewModel.simulating.collectAsStateWithLifecycle()

    // Al conectarse se pide la ubicación: sin ella no llegan pedidos cerca ni el cliente ve el punto en el mapa.
    // Si se negó dos veces, Android ya no muestra el diálogo: entonces se abren los ajustes de la app.
    var deniedForever by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        val ok = granted.values.any { it }
        val activity = context.findActivity()
        deniedForever = !ok && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION)
        viewModel.onLocationPermission(ok)
    }
    val askLocation = {
        if (deniedForever) {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            )
        } else {
            permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }
    // Al volver de los ajustes con el permiso dado, se empieza a mandar la ubicación sin tocar nada más
    LifecycleResumeEffect(Unit) {
        viewModel.recheckLocationPermission()
        onPauseOrDispose { }
    }

    val data = (dashboard as? UiState.Success)?.data
    val active = data?.profile?.status == "active"

    CourierShell(
        tab = if (active) CourierTab.HOME else null,
        onTab = onTab,
        onOrderFood = rememberOrderFood(onOrderFood),
        onLogout = onLogout
    ) {
        when (val state = dashboard) {
            is UiState.Error -> ErrorState(viewModel::retry, message = state.message)
            is UiState.Success -> {
                val profile = state.data.profile
                if (profile.status != "active") {
                    ApplicationStatus(profile, onApply)
                } else {
                    val online = profile.availability != "offline"
                    val activeOrder = state.data.activeOrder
                    OnlineCard(
                        online = online,
                        hasActiveOrder = activeOrder != null,
                        toggling = toggling,
                        onChange = { next ->
                            if (next && !hasLocationPermission(context)) askLocation()
                            viewModel.setOnline(next)
                        }
                    )
                    TodayCards(state.data)
                    if (online && gps == GpsStatus.Denied && activeOrder == null) {
                        Notice(tone = NoticeTone.Accent) { color ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Activá la ubicación para que te lleguen pedidos cerca y el cliente te vea en el mapa.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = color
                                )
                                CletaButton("Permitir ubicación", askLocation, variant = ButtonVariant.Outline, size = ButtonSize.Sm, icon = Lucide.LocateFixed)
                            }
                        }
                    }
                    when {
                        activeOrder != null -> ActiveDelivery(
                            order = activeOrder,
                            position = position,
                            busy = busy,
                            simulating = simulating,
                            onPickup = viewModel::pickup,
                            onDeliver = viewModel::deliver,
                            onSimulate = viewModel::simulate
                        )
                        online -> Offers(offers, claiming, viewModel::claim, viewModel::retryOffers)
                    }
                }
            }
            else -> PageSpinner()
        }
    }
}

@Composable
private fun ApplicationStatus(profile: CourierAccountDto, onApply: () -> Unit) {
    Column(Modifier.fillMaxWidth().card().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (profile.status) {
            "suspended" -> {
                Badge("Suspendido", tone = Tone.Danger)
                PageTitle("Tu perfil de repartidor está suspendido")
                Text(
                    "Mientras soporte lo revisa no podés tomar pedidos. Tu cuenta sigue funcionando para pedir comida.",
                    style = MaterialTheme.typography.bodyLarge, color = Ink2
                )
            }
            "rejected" -> {
                PageTitle("Tu solicitud no fue aprobada")
                Text(
                    "Si corregiste tus datos, podés enviarla de nuevo. Tu cuenta sigue funcionando para pedir comida.",
                    style = MaterialTheme.typography.bodyLarge, color = Ink2
                )
                CletaButton("Enviar la solicitud de nuevo", onApply)
            }
            else -> {
                Badge("En revisión", tone = Tone.Warning)
                PageTitle("Recibimos tu solicitud, ${firstName(profile.name) ?: profile.name}")
                Text(
                    "Soporte está revisando tus datos. Cuando te habilitemos vas a poder conectarte desde esta pantalla. " +
                        "Mientras tanto podés seguir pidiendo comida con tu cuenta.",
                    style = MaterialTheme.typography.bodyLarge, color = Ink2
                )
                Spacer(Modifier.height(4.dp))
                listOf(
                    "Revisamos tus datos y tu cédula",
                    "Te habilitamos para repartir",
                    "Te conectás y empezás a repartir en ${profile.vehicle}"
                ).forEachIndexed { index, step ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(28.dp).clip(CircleShape).background(if (index == 0) Brand600 else Canvas),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${index + 1}", style = MaterialTheme.typography.labelLarge, color = if (index == 0) White else Ink3)
                        }
                        Text(
                            step,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal),
                            color = if (index == 0) Ink else Ink2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineCard(online: Boolean, hasActiveOrder: Boolean, toggling: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().card(if (online) Brand600 else White).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (online) "Estás conectado" else "Estás desconectado",
                style = TextStyle(fontFamily = ArchivoWide, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp),
                color = if (online) White else Ink
            )
            Text(
                when {
                    hasActiveOrder -> "Terminá la entrega para desconectarte."
                    online -> "Te avisamos cuando haya pedidos cerca."
                    else -> "Conectate para recibir pedidos."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (online) White.copy(alpha = 0.8f) else Ink2
            )
        }
        Switch(
            checked = online,
            onCheckedChange = onChange,
            enabled = !toggling && !hasActiveOrder,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Brand600,
                checkedTrackColor = White,
                checkedBorderColor = White,
                uncheckedThumbColor = White,
                uncheckedTrackColor = Line,
                uncheckedBorderColor = Line,
                disabledCheckedThumbColor = Brand600,
                disabledCheckedTrackColor = White.copy(alpha = 0.7f)
            )
        )
    }
}

@Composable
private fun TodayCards(data: CourierDashboardDto) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard("Ganado hoy", money(data.summary.today.earnings), Modifier.weight(1f))
        StatCard("Entregas hoy", data.summary.today.deliveries.toString(), Modifier.weight(1f))
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.card().padding(16.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Ink2)
        Text(value, style = Money, color = Ink)
    }
}

// ── Pedidos disponibles ───────────────────────────────────────────────────────

@Composable
private fun Offers(state: UiState<List<OfferDto>>, claiming: Int?, onClaim: (OfferDto) -> Unit, onRetry: () -> Unit) {
    when (state) {
        is UiState.Error -> ErrorState(onRetry, message = state.message)
        is UiState.Success -> if (state.data.isEmpty()) {
            EmptyState(
                title = "Esperando pedidos",
                icon = Lucide.Clock,
                body = "Cuando un restaurante cerca confirme un pedido, aparece acá."
            )
        } else {
            SectionTitle("Pedidos disponibles")
            state.data.forEach { offer -> OfferCard(offer, loading = claiming == offer.id, enabled = claiming == null) { onClaim(offer) } }
        }
        else -> PageSpinner()
    }
}

@Composable
private fun OfferCard(offer: OfferDto, loading: Boolean, enabled: Boolean, onClaim: () -> Unit) {
    Column(Modifier.fillMaxWidth().card().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(money(offer.earnings), style = Money, color = Ink)
                if (offer.tip > 0) Text("Incluye ${money(offer.tip)} de propina", style = MaterialTheme.typography.bodyMedium, color = Brand700)
            }
            if (offer.ready) Badge("Listo para retirar", tone = Tone.Brand)
            else Badge("Listo a las ${clock(offer.readyEstimate)}", tone = Tone.Info)
        }
        Column {
            IconLine(Lucide.Store, offer.restaurant.name, strong = true)
            Text(offer.restaurant.address, style = MaterialTheme.typography.bodyMedium, color = Ink2)
        }
        DistanceRow(offer)
        offer.cashToCollect?.let { cash -> CashPill("Cobrás ${money(cash)} en efectivo") }
        CletaButton("Aceptar pedido", onClaim, Modifier.fillMaxWidth(), size = ButtonSize.Lg, loading = loading, enabled = enabled)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DistanceRow(offer: OfferDto) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        offer.pickupKm?.let { SmallLine(Lucide.Navigation, "Retiro a ${km(it)}") }
        SmallLine(Lucide.Bike, "Entrega de ${km(offer.dropoffKm)}")
        Text(plural(offer.itemCount, "producto", "productos"), style = MaterialTheme.typography.bodyMedium, color = Ink2)
    }
}

@Composable
private fun SmallLine(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = Ink2, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Ink2)
    }
}

@Composable
private fun IconLine(icon: ImageVector, text: String, strong: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = Ink2, modifier = Modifier.size(16.dp))
        Text(
            text,
            style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CashPill(text: String) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).background(Accent100).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Lucide.Banknote, contentDescription = null, tint = Accent700, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = Accent700)
    }
}

// ── Entrega en curso ──────────────────────────────────────────────────────────

@Composable
private fun ActiveDelivery(
    order: CourierOrderDto,
    position: GeoPoint?,
    busy: Boolean,
    simulating: Boolean,
    onPickup: () -> Unit,
    onDeliver: (onDone: () -> Unit) -> Unit,
    onSimulate: (GeoPoint, GeoPoint) -> Unit
) {
    val context = LocalContext.current
    var confirming by remember { mutableStateOf(false) }
    val pickedUp = order.status == "picked_up"
    val restaurant = order.restaurant.lat?.let { lat -> order.restaurant.lng?.let { lng -> GeoPoint(lat, lng) } }
    val destination = order.delivery?.lat?.let { lat -> order.delivery.lng?.let { lng -> GeoPoint(lat, lng) } }
    val markers = buildList {
        restaurant?.let { add(MapMarker(it, MarkerKind.Restaurant, order.restaurant.name)) }
        destination?.let { add(MapMarker(it, MarkerKind.Home, order.client.name)) }
        position?.let { add(MapMarker(it, MarkerKind.Courier, "Vos")) }
    }
    val openMaps: (GeoPoint) -> Unit = { point ->
        // Sin forzar el modo: Google Maps no tiene rutas en bicicleta en Costa Rica
        val url = "https://www.google.com/maps/dir/?api=1&destination=${point.lat},${point.lng}"
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
    val cash = order.payment.method == "cash"
    val total = order.pricing.total
    val change = order.payment.cashChangeFor?.let { it - total }?.takeIf { cash && it > 0 }

    Column(Modifier.fillMaxWidth().card()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Pedido #${order.id}", style = MaterialTheme.typography.labelLarge, color = Ink2, modifier = Modifier.weight(1f))
            Text("Ganás ${money(order.earnings ?: 0)}", style = MaterialTheme.typography.labelLarge, color = Ink)
        }
        Text(
            if (pickedUp) "Entregá el pedido" else "Retirá el pedido",
            style = TextStyle(fontFamily = ArchivoWide, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
            color = Ink,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        if (markers.isNotEmpty()) {
            OsmMap(
                center = restaurant ?: markers.first().point,
                markers = markers,
                route = true,
                fitToMarkers = true,
                modifier = Modifier.fillMaxWidth().height(224.dp).padding(top = 8.dp)
            )
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!pickedUp) {
                Column {
                    IconLine(Lucide.Store, order.restaurant.name, strong = true)
                    order.restaurant.address?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Ink2) }
                }
                if (order.status == "ready") {
                    Badge("Listo para retirar", tone = Tone.Brand)
                } else {
                    val readyAt = readyTime(order)
                    Badge(if (readyAt != null) "En preparación, listo a las $readyAt" else "En preparación", tone = Tone.Info)
                }
                Column {
                    order.items.forEach { item ->
                        Text("${item.quantity}× ${item.name}", style = MaterialTheme.typography.bodyMedium, color = Ink2)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CallButton(order.restaurant.phone, order.restaurant.name)
                    restaurant?.let { CletaButton("Cómo llegar", { openMaps(it) }, variant = ButtonVariant.Outline, size = ButtonSize.Sm, icon = Lucide.Navigation) }
                }
                // Se retira solo lo que el restaurante ya marcó como listo
                val ready = order.status == "ready"
                CletaButton("Ya lo retiré", onPickup, Modifier.fillMaxWidth(), size = ButtonSize.Lg, icon = Lucide.Package, loading = busy, enabled = ready)
                if (!ready) {
                    Text(
                        "Cuando el restaurante lo marque listo vas a poder retirarlo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Column {
                    IconLine(Lucide.MapPin, order.client.name, strong = true)
                    order.delivery?.let { delivery ->
                        Text(
                            delivery.line + (delivery.details?.takeIf { it.isNotBlank() }?.let { ". $it" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ink2
                        )
                    }
                    order.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Instrucciones: $notes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ink,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Canvas).padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                if (cash) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Accent100).padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("Cobrá ${money(total)} en efectivo", style = MaterialTheme.typography.titleSmall, color = Accent700)
                        if (change != null) {
                            Text(
                                "Paga con ${money(order.payment.cashChangeFor ?: 0)}: llevá ${money(change)} de vuelto",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Accent700
                            )
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Lucide.Check, contentDescription = null, tint = Brand700, modifier = Modifier.size(16.dp))
                        Text("Ya está pagado. No cobrás nada.", style = MaterialTheme.typography.bodyMedium, color = Brand700)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CallButton(order.client.phone, order.client.name)
                    destination?.let { CletaButton("Cómo llegar", { openMaps(it) }, variant = ButtonVariant.Outline, size = ButtonSize.Sm, icon = Lucide.Navigation) }
                }
                CletaButton("Marcar como entregado", { confirming = true }, Modifier.fillMaxWidth(), size = ButtonSize.Lg, icon = Lucide.Check)
            }
            // Demo: en el emulador el GPS no se mueve
            if (BuildConfig.DEMO && destination != null && restaurant != null) {
                CletaButton(
                    if (simulating) "Simulando recorrido…" else "Simular recorrido (demo)",
                    { onSimulate(position ?: restaurant, if (pickedUp) destination else restaurant) },
                    Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Ghost,
                    size = ButtonSize.Sm,
                    enabled = !simulating
                )
            }
        }
    }

    if (confirming) {
        CletaSheet(
            title = "¿Entregaste el pedido?",
            onDismiss = { confirming = false },
            footer = {
                CletaButton("Todavía no", { confirming = false }, variant = ButtonVariant.Ghost)
                CletaButton("Sí, lo entregué", { onDeliver { confirming = false } }, loading = busy)
            }
        ) {
            Text(
                if (cash) "Confirmá que cobraste ${money(total)} en efectivo." else "El cliente recibe un aviso y puede calificar la entrega.",
                style = MaterialTheme.typography.bodyLarge,
                color = Ink2
            )
        }
    }
}

// Hora en que el restaurante dijo que lo tiene listo: aceptado + minutos de preparación
private fun readyTime(order: CourierOrderDto): String? {
    val accepted = order.acceptedAt ?: return null
    val minutes = order.prepMinutes ?: return null
    return runCatching { clock(Instant.parse(accepted).plusSeconds(minutes * 60L).toString()) }.getOrNull()
}

// ── Ganancias ─────────────────────────────────────────────────────────────────

@Composable
fun CourierEarningsScreen(
    onTab: (CourierTab) -> Unit,
    onOrderFood: () -> Unit,
    onLogout: () -> Unit,
    viewModel: CourierEarningsViewModel = viewModel()
) {
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }

    CourierShell(CourierTab.EARNINGS, onTab, rememberOrderFood(onOrderFood), onLogout) {
        val data = (dashboard as? UiState.Success)?.data
        val items = (history as? UiState.Success)?.data
        when {
            dashboard is UiState.Error || history is UiState.Error -> ErrorState(viewModel::load, message = errorOf(dashboard, history))
            data == null || items == null -> PageSpinner()
            else -> {
                PageTitle("Ganancias")
                Periods(data)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Lucide.Star, contentDescription = null, tint = Accent400, modifier = Modifier.size(16.dp))
                    val rating = data.profile.rating
                    Text(
                        if (rating.count > 0) {
                            "Tu calificación: ${String.format(java.util.Locale.US, "%.1f", rating.average)} en " +
                                plural(rating.count, "entrega calificada", "entregas calificadas")
                        } else {
                            "Todavía no tenés calificaciones."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink2
                    )
                }
                SectionTitle("Entregas")
                if (items.isEmpty()) {
                    EmptyState(title = "Todavía no hiciste entregas", body = "Conectate desde Inicio para recibir pedidos.")
                } else {
                    History(items)
                }
            }
        }
    }
}

private fun errorOf(vararg states: UiState<*>): String =
    states.firstNotNullOfOrNull { (it as? UiState.Error)?.message } ?: "No se pudo cargar la información."

@Composable
private fun Periods(data: CourierDashboardDto) {
    val periods = listOf(
        "Hoy" to data.summary.today,
        "Esta semana" to data.summary.week,
        "Desde que empezaste" to data.summary.total
    )
    Column(Modifier.fillMaxWidth().card()) {
        periods.forEachIndexed { index, (label, period) ->
            if (index > 0) HorizontalDivider(color = Line)
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.titleSmall, color = Ink)
                    Text(plural(period.deliveries, "entrega", "entregas"), style = MaterialTheme.typography.bodyMedium, color = Ink2)
                }
                Text(money(period.earnings), style = Money.copy(fontSize = if (index == 0) 30.sp else 20.sp), color = Ink)
            }
        }
    }
}

@Composable
private fun History(items: List<CourierHistoryItemDto>) {
    Column(Modifier.fillMaxWidth().card()) {
        items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = Line)
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.restaurantName, style = MaterialTheme.typography.titleSmall, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${dateTime(item.deliveredAt ?: item.cancelledAt ?: item.createdAt)}, ${km(item.distanceKm)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ink2
                        )
                        item.courierStars?.let { stars ->
                            Spacer(Modifier.width(8.dp))
                            Icon(Lucide.Star, contentDescription = null, tint = Accent400, modifier = Modifier.size(12.dp))
                            Text(" $stars", style = MaterialTheme.typography.bodyMedium, color = Ink2)
                        }
                    }
                }
                if (item.status == "cancelled") Badge("Cancelado", tone = Tone.Danger)
                else Text(money(item.earnings), style = MaterialTheme.typography.titleSmall, color = Ink)
            }
        }
    }
}

// ── Cuenta ────────────────────────────────────────────────────────────────────

@Composable
fun CourierAccountScreen(
    onTab: (CourierTab) -> Unit,
    onOrderFood: () -> Unit,
    onLogout: () -> Unit,
    earnings: CourierEarningsViewModel = viewModel(),
    profileViewModel: ProfileViewModel = viewModel()
) {
    val dashboard by earnings.dashboard.collectAsStateWithLifecycle()
    val profile by profileViewModel.profile.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { earnings.refresh() }

    CourierShell(CourierTab.ACCOUNT, onTab, rememberOrderFood(onOrderFood), onLogout) {
        PageTitle("Cuenta")
        (dashboard as? UiState.Success)?.data?.profile?.let { courier ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Vehículo", courier.vehicle.replaceFirstChar { it.uppercase() }, Modifier.weight(1f), small = true)
                StatCard(
                    "Amonestaciones",
                    "${courier.warningsCount} de 4",
                    Modifier.weight(1f),
                    small = true,
                    color = if (courier.warningsCount >= 3) Danger600 else Ink
                )
            }
        }
        Text("Con 4 amonestaciones la cuenta se suspende hasta que soporte la revise.", style = MaterialTheme.typography.bodyMedium, color = Ink2)
        when (val state = profile) {
            is UiState.Error -> ErrorState(profileViewModel::load, message = state.message)
            is UiState.Success -> {
                Column(Modifier.fillMaxWidth().card().padding(16.dp)) {
                    SectionTitle("Datos personales", Modifier.padding(bottom = 16.dp))
                    PersonalDataForm(profileViewModel, state.data.email)
                }
                Column(Modifier.fillMaxWidth().card().padding(16.dp)) {
                    SectionTitle("Contraseña", Modifier.padding(bottom = 16.dp))
                    PasswordForm(profileViewModel)
                }
            }
            else -> PageSpinner()
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier, small: Boolean, color: Color = Ink) {
    Column(modifier.card().padding(16.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Ink2)
        Text(value, style = if (small) MaterialTheme.typography.titleSmall else Money, color = color)
    }
}

// ── Solicitud: "Repartí con nosotros" ─────────────────────────────────────────

private val VEHICLES = listOf("bicicleta" to "Bicicleta", "scooter" to "Scooter", "moto" to "Moto")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourierApplyScreen(onBack: () -> Unit, onSent: () -> Unit, viewModel: CourierApplyViewModel = viewModel()) {
    val app = LocalContext.current.applicationContext as CletaEatsApp
    val state by viewModel.state.collectAsStateWithLifecycle()
    val email by app.sessionManager.userEmailFlow.collectAsStateWithLifecycle(initialValue = null)

    Column(Modifier.fillMaxSize().background(White)) {
        BackBar(onBack)
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PageTitle("Repartí en Heredia cuando querás")
                Text("Llevá pedidos de restaurantes de tu zona y cobrá cada semana. Sin horarios fijos.", style = MaterialTheme.typography.bodyLarge, color = Ink2)
            }
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Benefit(Lucide.HandCoins, "Ganás por cada entrega", "La tarifa de envío completa y el 100 % de las propinas.")
                Benefit(Lucide.CalendarClock, "Vos decidís cuándo", "Te conectás cuando querés y tomás los pedidos que te sirven.")
                Benefit(Lucide.Bike, "En bici, scooter o moto", "Vos elegís qué pedidos tomar según la distancia.")
            }

            Column(Modifier.fillMaxWidth().card().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Enviá tu solicitud", style = MaterialTheme.typography.titleMedium, color = Ink)
                    Text("Ya tenés cuenta, así que solo faltan tus datos de repartidor.", style = MaterialTheme.typography.bodyMedium, color = Ink2)
                }
                Steps(email)
                HorizontalDivider(color = Line)
                Field("Cédula", hint = "9 dígitos, o 11–12 si es DIMEX.", error = state.fields["national_id"]) { isError ->
                    CletaInput(
                        state.nationalId,
                        viewModel::setNationalId,
                        placeholder = "1-2345-0678",
                        isError = isError,
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    )
                }
                Field("Vehículo", error = state.fields["vehicle"]) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VEHICLES.forEach { (value, label) ->
                            ChoicePill(label, selected = state.vehicle == value, onClick = { viewModel.setVehicle(value) })
                        }
                    }
                }
                state.error?.let { Notice(it) }
                CletaButton("Enviar solicitud", { viewModel.send(onSent) }, Modifier.fillMaxWidth(), size = ButtonSize.Lg, loading = state.sending)
            }
        }
    }
}

@Composable
private fun Benefit(icon: ImageVector, title: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(Brand50), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Brand700, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Ink)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = Ink2)
        }
    }
}

// Paso en el que va la persona: la cuenta ya está, faltan cédula y vehículo; después revisa soporte
@Composable
private fun Steps(email: String?) {
    val steps = listOf("Tu cuenta de CletaEats" to email, "Cédula y vehículo" to null, "Soporte revisa tu solicitud" to null)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        steps.forEachIndexed { index, (label, detail) ->
            val done = index == 0
            val current = index == 1
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(24.dp).clip(CircleShape).background(
                        when {
                            done -> Brand600
                            current -> Ink
                            else -> Canvas
                        }
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) Icon(Lucide.Check, contentDescription = "Listo", tint = White, modifier = Modifier.size(14.dp))
                    else Text("${index + 1}", style = MaterialTheme.typography.labelMedium, color = if (current) White else Ink3)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal),
                        color = when {
                            current -> Ink
                            done -> Ink2
                            else -> Ink3
                        }
                    )
                    if (done && detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Ink3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
