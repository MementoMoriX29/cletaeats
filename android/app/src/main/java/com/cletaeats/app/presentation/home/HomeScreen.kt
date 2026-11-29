@file:OptIn(ExperimentalLayoutApi::class)

package com.cletaeats.app.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cletaeats.app.core.session.DeliveryPlace
import com.cletaeats.app.core.utils.UiState
import com.cletaeats.app.data.local.entities.CartItemEntity
import com.cletaeats.app.data.remote.dto.AddressDto
import com.cletaeats.app.data.remote.dto.RestaurantDto
import com.cletaeats.app.presentation.components.ButtonSize
import com.cletaeats.app.presentation.components.ButtonVariant
import com.cletaeats.app.presentation.components.CartLines
import com.cletaeats.app.presentation.components.CategoryCircle
import com.cletaeats.app.presentation.components.CletaButton
import com.cletaeats.app.presentation.components.CletaIconButton
import com.cletaeats.app.presentation.components.CletaSheet
import com.cletaeats.app.presentation.components.Cover
import com.cletaeats.app.presentation.components.EmptyState
import com.cletaeats.app.presentation.components.ErrorState
import com.cletaeats.app.presentation.components.MainBottomBar
import com.cletaeats.app.presentation.components.MainTab
import com.cletaeats.app.presentation.components.RatingLabel
import com.cletaeats.app.presentation.components.Skeleton
import com.cletaeats.app.presentation.components.TextLink
import com.cletaeats.app.presentation.components.WheelMark
import com.cletaeats.app.presentation.components.km
import com.cletaeats.app.presentation.components.money
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.Archivo
import com.cletaeats.app.ui.theme.Brand50
import com.cletaeats.app.ui.theme.Brand600
import com.cletaeats.app.ui.theme.Brand700
import com.cletaeats.app.ui.theme.Canvas
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Ink3
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.TABULAR_NUMBERS
import com.cletaeats.app.ui.theme.White

// Inicio: el mismo que la web en el celular (encabezado con dirección y carrito, búsqueda,
// categorías y restaurantes).

@Composable
fun HomeScreen(
    onRestaurantClick: (Int) -> Unit,
    onCheckout: () -> Unit,
    onAddAddress: () -> Unit,
    onTab: (MainTab) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val place by viewModel.place.collectAsStateWithLifecycle()
    val addresses by viewModel.addresses.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val category by viewModel.category.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val restaurants by viewModel.restaurants.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()

    var choosingAddress by rememberSaveable { mutableStateOf(false) }
    var cartOpen by rememberSaveable { mutableStateOf(false) }
    // Sin direcciones guardadas se va directo al formulario (la web abre "Nueva dirección")
    val chooseAddress: () -> Unit = {
        if (addresses.isNullOrEmpty()) onAddAddress() else { choosingAddress = true }
    }
    val selectedCategory = category
    val heading = when {
        search.isNotBlank() -> "Resultados para “${search.trim()}”"
        selectedCategory != null -> selectedCategory
        place != null -> "Restaurantes cerca de vos"
        else -> "Restaurantes en Heredia"
    }

    Scaffold(
        topBar = {
            Header(
                place = place,
                cartCount = cart.sumOf { it.quantity },
                search = search,
                onSearch = viewModel::setSearch,
                onLocation = chooseAddress,
                onCart = { cartOpen = true }
            )
        },
        bottomBar = { MainBottomBar(MainTab.HOME, onTab) },
        containerColor = White
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 24.dp, bottom = 64.dp)) {
                if (place == null) {
                    item { ChooseAddressBanner(chooseAddress, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) }
                }
                if (categories.size > 1 && search.isBlank()) {
                    item {
                        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(categories, key = { it.category }) { item ->
                                CategoryCircle(item.category, selected = category == item.category) { viewModel.toggleCategory(item.category) }
                            }
                        }
                    }
                }
                item {
                    Heading(heading, showAll = search.isNotBlank() || selectedCategory != null, onShowAll = viewModel::showAll)
                }
                when (val state = restaurants) {
                    is UiState.Success -> if (state.data.isEmpty()) {
                        item {
                            EmptyState(
                                title = "No encontramos restaurantes",
                                icon = Lucide.SearchX,
                                body = "Probá con otra palabra, por ejemplo “casado” o “pizza”.",
                                action = { CletaButton("Ver todos los restaurantes", viewModel::showAll, variant = ButtonVariant.Outline) }
                            )
                        }
                    } else {
                        items(state.data, key = { it.id }) { restaurant ->
                            RestaurantTile(
                                restaurant,
                                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 32.dp).alpha(if (refreshing) 0.6f else 1f)
                            ) { onRestaurantClick(restaurant.id) }
                        }
                    }
                    is UiState.Error -> item { ErrorState(viewModel::retry, message = state.message) }
                    else -> items(4) {
                        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
                            Skeleton(Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                            Spacer(Modifier.height(12.dp))
                            Skeleton(Modifier.fillMaxWidth(0.66f).height(16.dp))
                            Spacer(Modifier.height(8.dp))
                            Skeleton(Modifier.fillMaxWidth(0.5f).height(12.dp))
                        }
                    }
                }
            }
        }
    }

    if (choosingAddress) {
        AddressSheet(
            addresses = addresses ?: emptyList(),
            selectedId = place?.addressId,
            onSelect = { address ->
                viewModel.selectAddress(address)
                choosingAddress = false
            },
            onAdd = {
                choosingAddress = false
                onAddAddress()
            },
            onDismiss = { choosingAddress = false }
        )
    }
    if (cartOpen) {
        CartSheet(
            items = cart,
            onQuantity = viewModel::setQuantity,
            onCheckout = {
                cartOpen = false
                onCheckout()
            },
            onDismiss = { cartOpen = false }
        )
    }
}

// ── Encabezado: logo, dirección de entrega, carrito y búsqueda ────────────────

@Composable
private fun Header(
    place: DeliveryPlace?,
    cartCount: Int,
    search: String,
    onSearch: (String) -> Unit,
    onLocation: () -> Unit,
    onCart: () -> Unit
) {
    Column(Modifier.background(White).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WheelMark()
            // La dirección ocupa el espacio libre; el carrito queda siempre a la derecha
            Box(Modifier.weight(1f)) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onLocation)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Lucide.MapPin, contentDescription = null, tint = Brand600, modifier = Modifier.size(16.dp))
                    Text(
                        place?.label ?: "Elegí dónde entregar",
                        style = MaterialTheme.typography.labelLarge,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(Lucide.ChevronDown, contentDescription = null, tint = Ink2, modifier = Modifier.size(16.dp))
                }
            }
            Row(
                Modifier
                    .height(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCart)
                    .semantics { contentDescription = "Carrito, $cartCount productos" }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Lucide.ShoppingBag, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
                if (cartCount > 0) {
                    Text(
                        "$cartCount",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR_NUMBERS),
                        color = White,
                        modifier = Modifier.clip(CircleShape).background(Brand600).padding(horizontal = 6.dp)
                    )
                }
            }
        }
        SearchBox(search, onSearch, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        HorizontalDivider(color = Line)
    }
}

@Composable
private fun SearchBox(value: String, onChange: (String) -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val style = TextStyle(fontFamily = Archivo, fontSize = 15.sp, color = Ink)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(Brand600),
        interactionSource = interaction,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(if (focused) White else Canvas)
            .then(if (focused) Modifier.border(2.dp, Brand600.copy(alpha = 0.3f), CircleShape) else Modifier),
        decorationBox = { inner ->
            Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Search, contentDescription = null, tint = Ink2, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text("Buscar restaurantes o platos", style = style, color = Ink3, maxLines = 1)
                    inner()
                }
                if (value.isNotEmpty()) CletaIconButton(Lucide.X, "Borrar búsqueda", { onChange("") }, size = 32.dp, iconSize = 16.dp, tint = Ink2)
            }
        }
    )
}

// ── Contenido ─────────────────────────────────────────────────────────────────

@Composable
private fun ChooseAddressBanner(onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand50).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Lucide.MapPin, contentDescription = null, tint = Brand600, modifier = Modifier.padding(top = 2.dp).size(20.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Ink)) { append("¿Dónde te lo llevamos?") }
                    append(" Con tu dirección te mostramos cuánto cuesta el envío y cuánto tarda.")
                },
                style = MaterialTheme.typography.bodyLarge,
                color = Ink2
            )
        }
        CletaButton("Elegir dirección", onClick, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun Heading(text: String, showAll: Boolean, onShowAll: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text, style = MaterialTheme.typography.headlineMedium, color = Ink, modifier = Modifier.weight(1f))
        if (showAll) TextLink("Ver todos", onShowAll, underline = false)
    }
}

@Composable
private fun RestaurantTile(restaurant: RestaurantDto, modifier: Modifier, onClick: () -> Unit) {
    val closed = !restaurant.isOpen
    val outOfRange = restaurant.delivery?.inRange == false
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp))) {
            Cover(restaurant.name, restaurant.category, restaurant.imageUrl, Modifier.fillMaxSize(), muted = closed || outOfRange)
            if (closed || outOfRange) {
                Text(
                    if (outOfRange) "Fuera de tu zona" else "Cerrado ahora",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Ink,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .shadow(1.dp, CircleShape)
                        .clip(CircleShape)
                        .background(White)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(restaurant.name, style = MaterialTheme.typography.titleSmall, color = Ink, modifier = Modifier.weight(1f))
            RatingLabel(restaurant.rating?.average ?: 0.0, restaurant.rating?.count ?: 0)
        }
        Spacer(Modifier.height(2.dp))
        val delivery = restaurant.delivery
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (delivery != null && outOfRange) {
                MetaItem(Lucide.MapPin, "A ${km(delivery.distanceKm)} de tu dirección")
            } else if (delivery != null) {
                MetaItem(Lucide.Clock, "${delivery.etaMin}–${delivery.etaMax} min")
                MetaItem(Lucide.Bike, "Envío ${money(delivery.deliveryFee)}")
            } else {
                Text(restaurant.category, style = MaterialTheme.typography.bodyMedium, color = Ink2)
            }
        }
    }
}

@Composable
private fun MetaItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = Ink2, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMBERS), color = Ink2)
    }
}

// ── Ventanas: dirección de entrega y carrito ──────────────────────────────────

@Composable
private fun AddressSheet(
    addresses: List<AddressDto>,
    selectedId: Int?,
    onSelect: (AddressDto) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit
) {
    CletaSheet(title = "¿Dónde te lo llevamos?", onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, Line, RoundedCornerShape(12.dp))) {
            addresses.forEachIndexed { index, address ->
                if (index > 0) HorizontalDivider(color = Line)
                Row(
                    Modifier.fillMaxWidth().clickable { onSelect(address) }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(address.label, style = MaterialTheme.typography.titleSmall, color = Ink)
                        Text(address.line, style = MaterialTheme.typography.bodyMedium, color = Ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (address.id == selectedId) {
                        Icon(Lucide.Check, contentDescription = "Seleccionada", tint = Brand600, modifier = Modifier.padding(top = 4.dp).size(20.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onAdd).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Lucide.Plus, contentDescription = null, tint = Brand700, modifier = Modifier.size(20.dp))
            Text("Agregar dirección", style = MaterialTheme.typography.titleSmall, color = Brand700)
        }
    }
}

@Composable
private fun CartSheet(
    items: List<CartItemEntity>,
    onQuantity: (Int, Int) -> Unit,
    onCheckout: () -> Unit,
    onDismiss: () -> Unit
) {
    val title = items.firstOrNull()?.restaurantName ?: "Tu pedido"
    if (items.isEmpty()) {
        CletaSheet(title = title, onDismiss = onDismiss) {
            EmptyState(title = "Tu carrito está vacío", icon = Lucide.ShoppingBag, body = "Agregá productos de un restaurante para empezar.")
        }
        return
    }
    val subtotal = items.sumOf { it.unitPrice * it.quantity }
    CletaSheet(
        title = title,
        onDismiss = onDismiss,
        footer = {
            CletaButton(onClick = onCheckout, size = ButtonSize.Lg, modifier = Modifier.fillMaxWidth()) {
                Text("Ir a pagar")
                Text(money(subtotal))
            }
        }
    ) {
        CartLines(items, onQuantity)
    }
}
