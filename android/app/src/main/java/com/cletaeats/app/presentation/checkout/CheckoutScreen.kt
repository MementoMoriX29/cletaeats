@file:OptIn(ExperimentalLayoutApi::class)

package com.cletaeats.app.presentation.checkout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cletaeats.app.BuildConfig
import com.cletaeats.app.core.payment.CardGateway
import com.cletaeats.app.data.remote.dto.AddressDto
import com.cletaeats.app.data.remote.dto.QuoteDto
import com.cletaeats.app.presentation.components.BackBar
import com.cletaeats.app.presentation.components.ButtonSize
import com.cletaeats.app.presentation.components.CartLines
import com.cletaeats.app.presentation.components.ChoicePill
import com.cletaeats.app.presentation.components.CletaButton
import com.cletaeats.app.presentation.components.CletaInput
import com.cletaeats.app.presentation.components.CletaTextArea
import com.cletaeats.app.presentation.components.EmptyState
import com.cletaeats.app.presentation.components.Field
import com.cletaeats.app.presentation.components.Notice
import com.cletaeats.app.presentation.components.NoticeTone
import com.cletaeats.app.presentation.components.PageTitle
import com.cletaeats.app.presentation.components.PriceBreakdown
import com.cletaeats.app.presentation.components.SectionTitle
import com.cletaeats.app.presentation.components.Skeleton
import com.cletaeats.app.presentation.components.TextLink
import com.cletaeats.app.presentation.components.km
import com.cletaeats.app.presentation.components.money
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.Brand50
import com.cletaeats.app.ui.theme.Brand600
import com.cletaeats.app.ui.theme.Brand700
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Ink3
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.LineStrong
import com.cletaeats.app.ui.theme.White

// Confirmar el pedido, igual que la web: entrega, pago, propina y el resumen con el botón.

@Composable
fun CheckoutScreen(
    onBack: () -> Unit,
    onOpenRestaurant: (Int) -> Unit,
    onAddAddress: () -> Unit,
    onOrderPlaced: (orderId: Int) -> Unit,
    onBrowse: () -> Unit,
    viewModel: CheckoutViewModel = viewModel()
) {
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val place by viewModel.place.collectAsStateWithLifecycle()
    val addresses by viewModel.addresses.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val tip by viewModel.tip.collectAsStateWithLifecycle()
    val customTip by viewModel.customTip.collectAsStateWithLifecycle()
    val payment by viewModel.payment.collectAsStateWithLifecycle()
    val errors by viewModel.errors.collectAsStateWithLifecycle()
    val formError by viewModel.formError.collectAsStateWithLifecycle()
    val quote by viewModel.quote.collectAsStateWithLifecycle()
    val placing by viewModel.placing.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.placed.collect { onOrderPlaced(it) } }

    Column(Modifier.fillMaxSize().background(White)) {
        BackBar(onBack)
        if (cart.isEmpty()) {
            EmptyState(
                title = "Tu carrito está vacío",
                icon = Lucide.ShoppingBag,
                body = "Elegí un restaurante y agregá lo que se te antoje.",
                action = { CletaButton("Ver restaurantes", onBrowse) },
                modifier = Modifier.padding(top = 48.dp)
            )
            return@Column
        }
        val restaurantId = cart.first().restaurantId
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 96.dp)
        ) {
            PageTitle("Confirmá tu pedido")
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("De ", style = MaterialTheme.typography.bodyLarge, color = Ink2)
                Text(
                    cart.first().restaurantName,
                    style = MaterialTheme.typography.titleSmall.copy(textDecoration = TextDecoration.Underline),
                    color = Ink,
                    modifier = Modifier.clickable(role = Role.Button) { onOpenRestaurant(restaurantId) }
                )
            }
            Spacer(Modifier.height(32.dp))

            Section("Entrega", first = true, aside = {
                if (!addresses.isNullOrEmpty()) {
                    Row(
                        Modifier.clickable(role = Role.Button, onClick = onAddAddress),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Lucide.Plus, contentDescription = null, tint = Brand700, modifier = Modifier.size(16.dp))
                        Text("Nueva dirección", style = MaterialTheme.typography.labelLarge, color = Brand700)
                    }
                }
            }) {
                DeliveryChoices(addresses, place?.addressId, viewModel::selectAddress, onAddAddress)
                Spacer(Modifier.height(16.dp))
                Field("Instrucciones para el repartidor (opcional)") {
                    CletaTextArea(notes, viewModel::setNotes, rows = 2, maxLength = 200)
                }
            }

            Section("Pago") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MethodChoice(Lucide.CreditCard, "Tarjeta", payment.method == PaymentMethod.CARD) {
                        viewModel.updatePayment(null) { it.copy(method = PaymentMethod.CARD) }
                    }
                    MethodChoice(Lucide.Smartphone, "SINPE", payment.method == PaymentMethod.SINPE) {
                        viewModel.updatePayment(null) { it.copy(method = PaymentMethod.SINPE) }
                    }
                    MethodChoice(Lucide.Banknote, "Efectivo", payment.method == PaymentMethod.CASH) {
                        viewModel.updatePayment(null) { it.copy(method = PaymentMethod.CASH) }
                    }
                }
                Spacer(Modifier.height(16.dp))
                when (payment.method) {
                    PaymentMethod.CARD -> CardForm(payment, errors, viewModel::updatePayment, viewModel::useDemoCard)
                    PaymentMethod.SINPE -> SinpeForm(payment, errors["sinpe"] ?: errors["payment.sinpe_reference"], quote.quote, cart.first().restaurantName) {
                        viewModel.updatePayment("sinpe") { form -> form.copy(sinpeReference = it.take(30)) }
                    }
                    PaymentMethod.CASH -> CashChoice(quote.quote?.total, payment.cashFor) { amount ->
                        viewModel.updatePayment(null) { it.copy(cashFor = amount) }
                    }
                }
            }

            Section("Propina para el repartidor") {
                Text("El 100 % es para quien te lleva el pedido.", style = MaterialTheme.typography.bodyMedium, color = Ink2)
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TIPS.forEach { amount ->
                        ChoicePill(if (amount == 0) "Sin propina" else money(amount), selected = customTip.isEmpty() && tip == amount, onClick = { viewModel.setTip(amount) })
                    }
                    CletaInput(
                        value = customTip,
                        onValueChange = viewModel::setCustomTip,
                        placeholder = "Otro monto",
                        keyboardType = KeyboardType.Number,
                        shape = CircleShape,
                        height = 36.dp,
                        modifier = Modifier.width(128.dp)
                    )
                }
                if (customTip.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Máximo ${money(MAX_TIP)}", style = MaterialTheme.typography.bodySmall, color = Ink3)
                }
            }

            Spacer(Modifier.height(32.dp))
            Summary(
                quote = quote,
                hasPlace = place != null,
                cartContent = { CartLines(cart, viewModel::setQuantity) },
                formError = formError,
                placing = placing,
                payingByCard = payment.method == PaymentMethod.CARD,
                onRetry = viewModel::retryQuote,
                onPlace = viewModel::placeOrder
            )
        }
    }
}

/** Sección con su título; desde la segunda lleva una línea arriba (como la web). */
@Composable
private fun Section(
    title: String,
    first: Boolean = false,
    aside: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit
) {
    Column {
        if (!first) {
            Spacer(Modifier.height(24.dp))
            HorizontalDivider(color = Line)
            Spacer(Modifier.height(24.dp))
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(title, Modifier.weight(1f))
            aside()
        }
        content()
    }
}

/** Opción elegible (dirección, forma de pago): elegida queda con fondo verde claro y borde verde. */
@Composable
private fun ChoiceBox(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (selected) Brand50 else White)
            .border(if (selected) 2.dp else 1.dp, if (selected) Brand600 else LineStrong, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
    ) { content() }
}

@Composable
private fun DeliveryChoices(addresses: List<AddressDto>?, selectedId: Int?, onSelect: (AddressDto) -> Unit, onAdd: () -> Unit) {
    when {
        addresses == null -> Skeleton(Modifier.fillMaxWidth().height(64.dp))
        addresses.isEmpty() -> {
            val dash = with(androidx.compose.ui.platform.LocalDensity.current) { floatArrayOf(6.dp.toPx(), 4.dp.toPx()) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .drawBehind {
                        drawRoundRect(
                            color = LineStrong,
                            cornerRadius = CornerRadius(12.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(dash))
                        )
                    }
                    .clickable(onClick = onAdd)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Lucide.Plus, contentDescription = null, tint = Brand600, modifier = Modifier.size(20.dp))
                Text("Agregar dirección de entrega", style = MaterialTheme.typography.titleSmall, color = Ink)
            }
        }
        else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            addresses.forEach { address ->
                val selected = address.id == selectedId
                ChoiceBox(selected, { onSelect(address) }, Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Lucide.MapPin, contentDescription = null, tint = if (selected) Brand600 else Ink3, modifier = Modifier.size(20.dp))
                        Column(Modifier.weight(1f)) {
                            Text(address.label, style = MaterialTheme.typography.titleSmall, color = Ink)
                            Text(address.line, style = MaterialTheme.typography.bodyMedium, color = Ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

// En el celular el ícono va arriba del texto: las tres opciones caben en una fila
@Composable
private fun RowScope.MethodChoice(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    ChoiceBox(selected, onClick, Modifier.weight(1f)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CardForm(
    form: PaymentForm,
    errors: Map<String, String>,
    onUpdate: (String?, (PaymentForm) -> PaymentForm) -> Unit,
    onDemoCard: () -> Unit
) {
    val brand = CardGateway.detectBrand(CardGateway.digits(form.cardNumber))
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (BuildConfig.DEMO) {
            Notice(tone = NoticeTone.Accent) { color ->
                Text(
                    buildAnnotatedString {
                        append("Demo: no se cobra nada. Usá la tarjeta de prueba ")
                        withLink(
                            LinkAnnotation.Clickable(
                                "demo-card",
                                TextLinkStyles(SpanStyle(fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline))
                            ) { onDemoCard() }
                        ) { append(CardGateway.DEMO_CARD) }
                        append(".")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = color
                )
            }
        }
        Field("Número de tarjeta", error = errors["number"]) { isError ->
            CletaInput(
                value = form.cardNumber,
                onValueChange = { value -> onUpdate("number") { it.copy(cardNumber = CardGateway.formatNumber(value)) } },
                placeholder = "0000 0000 0000 0000",
                isError = isError,
                keyboardType = KeyboardType.Number,
                cursorAtEnd = true,
                // La marca aparece a la derecha en cuanto se reconoce (Visa, Mastercard, American Express)
                trailing = { brand?.let { Text(it.label, style = MaterialTheme.typography.labelLarge, color = Ink2, modifier = Modifier.padding(end = 8.dp)) } }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Field("Vencimiento", Modifier.weight(1f), error = errors["expiry"]) { isError ->
                CletaInput(
                    value = form.cardExpiry,
                    onValueChange = { value -> onUpdate("expiry") { it.copy(cardExpiry = CardGateway.formatExpiry(value)) } },
                    placeholder = "MM/AA",
                    isError = isError,
                    keyboardType = KeyboardType.Number,
                    cursorAtEnd = true
                )
            }
            Field("Código de seguridad", Modifier.weight(1f), error = errors["cvc"]) { isError ->
                CletaInput(
                    value = form.cardCvc,
                    onValueChange = { value -> onUpdate("cvc") { it.copy(cardCvc = CardGateway.digits(value).take(CardGateway.cvcLength(it.cardNumber))) } },
                    placeholder = if (brand == CardGateway.Brand.AMEX) "4 dígitos" else "3 dígitos",
                    isError = isError,
                    keyboardType = KeyboardType.NumberPassword
                )
            }
        }
        Field("Nombre en la tarjeta", error = errors["name"]) { isError ->
            CletaInput(
                value = form.cardName,
                onValueChange = { value -> onUpdate("name") { it.copy(cardName = value.take(60)) } },
                isError = isError,
                capitalization = KeyboardCapitalization.Words
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Lucide.Lock, contentDescription = null, tint = Ink3, modifier = Modifier.padding(top = 2.dp).size(16.dp))
            Text(
                "Los datos de la tarjeta van directo a la pasarela de pago. CletaEats solo guarda la marca y los últimos 4 dígitos.",
                style = MaterialTheme.typography.bodyMedium,
                color = Ink3
            )
        }
    }
}

@Composable
private fun SinpeForm(form: PaymentForm, error: String?, quote: QuoteDto?, restaurantName: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (BuildConfig.DEMO) {
            Notice("Demo: no hagas ninguna transferencia. Escribí cualquier número de comprobante, por ejemplo 123456.", tone = NoticeTone.Accent)
        } else {
            Text(
                buildAnnotatedString {
                    append("Hacé un SINPE Móvil por ")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Ink)) { append(quote?.let { money(it.total) } ?: "…") }
                    append(" al ")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Ink)) { append(quote?.restaurant?.sinpePhone ?: "…") }
                    append(" ($restaurantName) y escribí el número de comprobante. El restaurante lo verifica antes de aceptar.")
                },
                style = MaterialTheme.typography.bodyLarge,
                color = Ink2
            )
        }
        Field("Número de comprobante", error = error) { isError ->
            CletaInput(form.sinpeReference, onChange, isError = isError, keyboardType = KeyboardType.Number, maxLength = 30)
        }
    }
}

@Composable
private fun CashChoice(total: Int?, cashFor: Int?, onChoose: (Int?) -> Unit) {
    Column {
        Text("Le pagás al repartidor cuando llega. ¿Con cuánto vas a pagar?", style = MaterialTheme.typography.bodyLarge, color = Ink2)
        if (total != null) {
            // El monto exacto y los siguientes billetes redondos
            val options = (listOf(total) + listOf(5_000, 10_000, 20_000).map { step -> ((total + step - 1) / step) * step }).distinct().take(4)
            // El monto elegido deja de valer si el total sube por encima (al agregar propina, por ejemplo)
            val chosen = cashFor?.takeIf { it >= total }
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { index, amount ->
                    ChoicePill(
                        text = if (index == 0) "Monto exacto" else money(amount),
                        selected = chosen == amount || (index == 0 && chosen == null),
                        onClick = { onChoose(if (index == 0) null else amount) }
                    )
                }
            }
            if (chosen != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    buildAnnotatedString {
                        append("Tu vuelto: ")
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Ink)) { append(money(chosen - total)) }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink2
                )
            }
        }
    }
}

@Composable
private fun Summary(
    quote: QuoteState,
    hasPlace: Boolean,
    cartContent: @Composable () -> Unit,
    formError: String?,
    placing: Boolean,
    payingByCard: Boolean,
    onRetry: () -> Unit,
    onPlace: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val data = quote.quote
    val closed = data != null && !data.restaurant.isOpen
    val outOfRange = data?.inRange == false
    Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, Line, shape).padding(20.dp)) {
        SectionTitle("Resumen")
        cartContent()
        HorizontalDivider(color = Line, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
        when {
            data != null -> Column(Modifier.alpha(if (quote.loading) 0.6f else 1f)) {
                PriceBreakdown(
                    subtotal = data.subtotal,
                    deliveryFee = data.deliveryFee,
                    serviceFee = data.serviceFee,
                    tip = data.tip,
                    total = data.total,
                    ivaIncluded = data.ivaIncluded,
                    isHoliday = data.isHoliday,
                    distanceKm = data.distanceKm
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Llega en ${data.etaMin}–${data.etaMax} min después de que el restaurante lo confirme.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink2
                )
            }
            quote.error != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Notice(quote.error)
                TextLink("Intentar de nuevo", onRetry)
            }
            hasPlace -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Skeleton(Modifier.fillMaxWidth().height(16.dp))
                Skeleton(Modifier.fillMaxWidth().height(16.dp))
                Skeleton(Modifier.fillMaxWidth().height(24.dp))
            }
            else -> Text("Elegí la dirección de entrega para calcular el envío.", style = MaterialTheme.typography.bodyMedium, color = Ink2)
        }
        if (closed) Notice("El restaurante cerró. Podés pedir más tarde.", Modifier.padding(top = 12.dp))
        else if (outOfRange && data != null) {
            Notice(
                "Esta dirección queda a ${km(data.distanceKm)} del restaurante y entregamos hasta 15 km. Elegí una dirección más cerca.",
                Modifier.padding(top = 12.dp)
            )
        }
        formError?.let { Notice(it, Modifier.padding(top = 12.dp)) }
        CletaButton(
            onClick = onPlace,
            size = ButtonSize.Lg,
            enabled = data != null && !closed && !outOfRange && !quote.loading,
            loading = placing,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 16.dp).fillMaxWidth()
        ) {
            if (!placing) Icon(Lucide.Check, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(if (placing && payingByCard) "Procesando pago" else "Hacer pedido", modifier = Modifier.weight(1f))
            data?.let { Text(money(it.total)) }
        }
    }
}
