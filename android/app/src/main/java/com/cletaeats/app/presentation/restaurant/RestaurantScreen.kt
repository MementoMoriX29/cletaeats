@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.cletaeats.app.presentation.restaurant

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cletaeats.app.core.utils.UiState
import com.cletaeats.app.data.remote.dto.ProductDto
import com.cletaeats.app.data.remote.dto.RestaurantDetailDto
import com.cletaeats.app.presentation.components.Badge
import com.cletaeats.app.presentation.components.ButtonSize
import com.cletaeats.app.presentation.components.ButtonVariant
import com.cletaeats.app.presentation.components.CletaButton
import com.cletaeats.app.presentation.components.CletaIconButton
import com.cletaeats.app.presentation.components.CletaSheet
import com.cletaeats.app.presentation.components.Cover
import com.cletaeats.app.presentation.components.EmptyState
import com.cletaeats.app.presentation.components.ErrorState
import com.cletaeats.app.presentation.components.PageSpinner
import com.cletaeats.app.presentation.components.ProductPhoto
import com.cletaeats.app.presentation.components.RatingLabel
import com.cletaeats.app.presentation.components.TextLink
import com.cletaeats.app.presentation.components.Tone
import com.cletaeats.app.presentation.components.coverForeground
import com.cletaeats.app.presentation.components.initials
import com.cletaeats.app.presentation.components.km
import com.cletaeats.app.presentation.components.money
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.ArchivoWide
import com.cletaeats.app.ui.theme.Canvas
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Ink3
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.TABULAR_NUMBERS
import com.cletaeats.app.ui.theme.White
import kotlinx.coroutines.launch

// Ficha del restaurante, igual que la web en el celular: portada, datos, secciones del menú
// y el botón "Ver pedido" abajo cuando hay productos de este restaurante en el carrito.

@Composable
fun RestaurantScreen(
    onBack: () -> Unit,
    onCheckout: () -> Unit,
    viewModel: RestaurantViewModel = viewModel()
) {
    val state by viewModel.restaurant.collectAsStateWithLifecycle()
    val notFound by viewModel.notFound.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val pendingSwitch by viewModel.pendingSwitch.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(White)) {
        when (val current = state) {
            is UiState.Success -> {
                val restaurant = current.data
                val inThisCart = cart.isNotEmpty() && cart.first().restaurantId == restaurant.id
                Menu(
                    restaurant = restaurant,
                    quantities = if (inThisCart) cart.associate { it.productId to it.quantity } else emptyMap(),
                    bottomSpace = if (inThisCart) 112.dp else 64.dp,
                    onBack = onBack,
                    onAdd = viewModel::add
                )
                if (inThisCart) {
                    CletaButton(
                        onClick = onCheckout,
                        size = ButtonSize.Lg,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .fillMaxWidth()
                            .shadow(8.dp, CircleShape)
                    ) {
                        Icon(Lucide.ShoppingBag, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text("Ver pedido (${cart.sumOf { it.quantity }})")
                        Text(money(cart.sumOf { it.unitPrice * it.quantity }))
                    }
                }
            }
            is UiState.Error -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
                FloatingBack(onBack)
                if (notFound) {
                    EmptyState(
                        title = "Este restaurante no está disponible",
                        body = "Puede que ya no esté en CletaEats.",
                        action = { TextLink("Ver otros restaurantes", onBack) },
                        modifier = Modifier.padding(top = 48.dp)
                    )
                } else {
                    ErrorState(viewModel::load, message = current.message)
                }
            }
            else -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
                FloatingBack(onBack)
                PageSpinner()
            }
        }
    }

    pendingSwitch?.let { pending ->
        CletaSheet(
            title = "¿Empezar un pedido nuevo?",
            onDismiss = viewModel::dismissSwitch,
            footer = {
                CletaButton("Seguir con el actual", viewModel::dismissSwitch, variant = ButtonVariant.Ghost)
                CletaButton("Empezar nuevo", viewModel::confirmSwitch)
            }
        ) {
            Text(
                buildAnnotatedString {
                    append("Tu carrito tiene productos de ")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Ink)) { append(pending.currentRestaurant) }
                    append(". Cada pedido es de un solo restaurante: si seguís, se vacía.")
                },
                style = MaterialTheme.typography.bodyLarge,
                color = Ink2
            )
        }
    }
}

@Composable
private fun FloatingBack(onBack: () -> Unit, modifier: Modifier = Modifier) {
    CletaIconButton(
        Lucide.ArrowLeft,
        "Volver",
        onBack,
        background = White,
        modifier = modifier.padding(8.dp).shadow(4.dp, CircleShape)
    )
}

@Composable
private fun Menu(
    restaurant: RestaurantDetailDto,
    quantities: Map<Int, Int>,
    bottomSpace: Dp,
    onBack: () -> Unit,
    onAdd: (ProductDto) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val tabsOffset = with(LocalDensity.current) { 56.dp.roundToPx() }
    // Posición de cada sección en la lista: 0 es la portada y 1 la barra de secciones
    val sectionIndex = remember(restaurant) {
        var next = 2
        restaurant.menu.map { section -> next.also { next += 1 + section.products.size } }
    }

    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = bottomSpace)) {
        item { Header(restaurant, onBack) }
        stickyHeader {
            Column(Modifier.background(White)) {
                LazyRow(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(restaurant.menu) { index, section ->
                        Text(
                            section.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = Ink2,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { scope.launch { listState.animateScrollToItem(sectionIndex[index], -tabsOffset) } }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                HorizontalDivider(color = Line)
            }
        }
        restaurant.menu.forEach { section ->
            item(key = "section-${section.name}") {
                Text(
                    section.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = Ink,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 12.dp)
                )
            }
            items(section.products, key = { it.id }) { product ->
                ProductTile(
                    product = product,
                    quantity = quantities[product.id] ?: 0,
                    enabled = restaurant.isOpen && restaurant.delivery?.inRange != false && product.available,
                    onAdd = { onAdd(product) },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun Header(restaurant: RestaurantDetailDto, onBack: () -> Unit) {
    Column {
        // Portada y, encima del borde, el "logo" redondo con las iniciales
        Box(Modifier.fillMaxWidth().height(200.dp)) {
            Cover(restaurant.name, restaurant.category, restaurant.imageUrl, Modifier.fillMaxWidth().height(160.dp), showMonogram = false)
            FloatingBack(onBack, Modifier.statusBarsPadding())
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp)
                    .size(80.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(White)
                    .border(4.dp, White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    initials(restaurant.name),
                    style = TextStyle(fontFamily = ArchivoWide, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
                    color = coverForeground(restaurant.category)
                )
            }
        }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(restaurant.name, style = MaterialTheme.typography.displaySmall, color = Ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RatingLabel(restaurant.rating?.average ?: 0.0, restaurant.rating?.count ?: 0)
                Text(restaurant.category, style = MaterialTheme.typography.bodyMedium, color = Ink2)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Lucide.MapPin, contentDescription = null, tint = Ink2, modifier = Modifier.size(14.dp))
                    Text(restaurant.address, style = MaterialTheme.typography.bodyMedium, color = Ink2)
                }
            }
            restaurant.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyLarge, color = Ink2, modifier = Modifier.padding(top = 4.dp))
            }
            FlowRow(
                Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!restaurant.isOpen) Badge("Cerrado ahora", tone = Tone.Danger, modifier = Modifier.align(Alignment.CenterVertically))
                val delivery = restaurant.delivery
                if (delivery?.inRange == false) {
                    Badge("Fuera de tu zona", tone = Tone.Danger, modifier = Modifier.align(Alignment.CenterVertically))
                } else if (delivery != null) {
                    InfoChip(Lucide.Clock, "${delivery.etaMin}–${delivery.etaMax} min")
                    InfoChip(Lucide.Bike, "Envío ${money(delivery.deliveryFee)}")
                }
            }
            restaurant.delivery?.takeIf { it.inRange == false }?.let { delivery ->
                Text(
                    "Queda a ${km(delivery.distanceKm)} de tu dirección y entregamos hasta 15 km. Elegí una dirección más cerca para pedir acá.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink2,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InfoChip(icon: ImageVector, text: String) {
    Row(
        Modifier.clip(CircleShape).background(Canvas).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR_NUMBERS), color = Ink)
    }
}

// Tarjeta del plato: nombre, descripción y precio a la izquierda; la foto a la derecha con el "+" encima
@Composable
private fun ProductTile(product: ProductDto, quantity: Int, enabled: Boolean, onAdd: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, Line, shape)
            .clickable(enabled = enabled, onClick = onAdd)
            .semantics { contentDescription = "Agregar ${product.name}, ${money(product.price)}" }
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(product.name, style = MaterialTheme.typography.titleSmall, color = if (product.available) Ink else Ink3)
            product.description?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = Ink2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    money(product.price),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFeatureSettings = TABULAR_NUMBERS,
                        textDecoration = if (product.available) TextDecoration.None else TextDecoration.LineThrough
                    ),
                    color = if (product.available) Ink else Ink3
                )
                if (!product.available) Badge("Agotado")
            }
        }
        if (product.imageUrl != null) {
            Box(Modifier.align(Alignment.CenterVertically).size(width = 128.dp, height = 96.dp).clip(RoundedCornerShape(8.dp))) {
                ProductPhoto(product.imageUrl, Modifier.fillMaxSize(), muted = !product.available)
                if (product.available) AddBadge(quantity, floating = true, enabled = enabled, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp))
            }
        } else if (product.available) {
            AddBadge(quantity, floating = false, enabled = enabled, modifier = Modifier.align(Alignment.Bottom))
        }
    }
}

/** El "+" (o la cantidad que ya está en el carrito). */
@Composable
private fun AddBadge(quantity: Int, floating: Boolean, enabled: Boolean, modifier: Modifier) {
    val background = when {
        quantity > 0 -> Ink
        floating -> White
        else -> Canvas
    }
    Box(
        modifier
            .height(36.dp)
            .then(if (quantity > 0) Modifier.defaultMinSize(minWidth = 36.dp) else Modifier.width(36.dp))
            .then(if (floating) Modifier.shadow(4.dp, CircleShape) else Modifier)
            .clip(CircleShape)
            .background(background)
            .then(if (quantity > 0) Modifier.padding(horizontal = 12.dp) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (quantity > 0) {
            Text("$quantity", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = TABULAR_NUMBERS), color = White)
        } else {
            Icon(Lucide.Plus, contentDescription = null, tint = if (enabled) Ink else Ink.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
        }
    }
}
