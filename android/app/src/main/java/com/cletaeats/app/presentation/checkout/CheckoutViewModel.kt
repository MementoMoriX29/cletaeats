package com.cletaeats.app.presentation.checkout

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cletaeats.app.CletaEatsApp
import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.core.payment.CardGateway
import com.cletaeats.app.core.session.DeliveryPlace
import com.cletaeats.app.data.local.entities.CartItemEntity
import com.cletaeats.app.data.remote.dto.AddressDto
import com.cletaeats.app.data.remote.dto.CartLineRequest
import com.cletaeats.app.data.remote.dto.CreateOrderRequest
import com.cletaeats.app.data.remote.dto.DeliveryRequest
import com.cletaeats.app.data.remote.dto.PaymentRequest
import com.cletaeats.app.data.remote.dto.QuoteDto
import com.cletaeats.app.data.remote.dto.QuoteRequest
import com.cletaeats.app.presentation.components.Toasts
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PaymentMethod(val apiName: String) { CARD("card"), SINPE("sinpe"), CASH("cash") }

/** Lo que la persona escribe en el formulario de pago. */
data class PaymentForm(
    val method: PaymentMethod = PaymentMethod.CARD,
    val cardNumber: String = "",
    val cardExpiry: String = "",
    val cardCvc: String = "",
    val cardName: String = "",
    val sinpeReference: String = "",
    // Efectivo: con cuánto paga (null = monto exacto)
    val cashFor: Int? = null
)

/** Cotización del servidor: se sigue mostrando la anterior mientras llega la nueva. */
data class QuoteState(val quote: QuoteDto? = null, val loading: Boolean = false, val error: String? = null)

val TIPS = listOf(0, 500, 1000, 1500)
/** Propina máxima: la misma que acepta el servidor (backend/src/services/pricing.js). */
const val MAX_TIP = 10_000

/**
 * Confirmar el pedido: dirección, pago, propina y resumen, igual que en la web.
 * El total lo calcula siempre el servidor (cotización) cuando cambia el carrito, la dirección o la
 * propina; al confirmar se manda el total que vio la persona y, si cambió, el servidor avisa en lugar
 * de cobrar otro monto.
 */
@OptIn(FlowPreview::class)
class CheckoutViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CletaEatsApp

    val cart = app.cartRepository.items.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val place = app.deliveryPlaceStore.place.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val addresses: StateFlow<List<AddressDto>?> = app.addressRepository.addresses

    private val _notes = MutableStateFlow("")
    val notes: StateFlow<String> = _notes.asStateFlow()

    // Propina elegida de las opciones, u otro monto escrito
    private val _tip = MutableStateFlow(0)
    val tip: StateFlow<Int> = _tip.asStateFlow()
    private val _customTip = MutableStateFlow("")
    val customTip: StateFlow<String> = _customTip.asStateFlow()

    private val _payment = MutableStateFlow(PaymentForm())
    val payment: StateFlow<PaymentForm> = _payment.asStateFlow()

    private val _errors = MutableStateFlow<Map<String, String>>(emptyMap())
    val errors: StateFlow<Map<String, String>> = _errors.asStateFlow()

    private val _formError = MutableStateFlow<String?>(null)
    val formError: StateFlow<String?> = _formError.asStateFlow()

    private val _quote = MutableStateFlow(QuoteState())
    val quote: StateFlow<QuoteState> = _quote.asStateFlow()

    private val _placing = MutableStateFlow(false)
    val placing: StateFlow<Boolean> = _placing.asStateFlow()

    // Pedido creado: la pantalla navega al seguimiento
    private val placedChannel = Channel<Int>(Channel.BUFFERED)
    val placed = placedChannel.receiveAsFlow()

    private val requote = MutableStateFlow(0)

    private val tipAmount = combine(_tip, _customTip) { tip, custom ->
        if (custom.isNotEmpty()) (custom.toIntOrNull() ?: 0).coerceIn(0, MAX_TIP) else tip
    }

    init {
        viewModelScope.launch { app.addressRepository.refresh() }
        viewModelScope.launch {
            combine(
                app.cartRepository.items.map { items -> items.map { it.productId to it.quantity } to items.firstOrNull()?.restaurantId },
                app.deliveryPlaceStore.place,
                tipAmount,
                requote
            ) { lines, place, tip, _ -> Triple(lines, place, tip) }
                .debounce(250)
                .collectLatest { (lines, place, tip) ->
                    val (items, restaurantId) = lines
                    if (items.isEmpty() || restaurantId == null || place == null) {
                        _quote.value = QuoteState()
                        return@collectLatest
                    }
                    _quote.update { it.copy(loading = true, error = null) }
                    val request = QuoteRequest(restaurantId, items.map { CartLineRequest(it.first, it.second) }, delivery(place), tip)
                    when (val result = app.orderRepository.quote(request)) {
                        is ApiResult.Ok -> _quote.value = QuoteState(result.data)
                        is ApiResult.Failure -> {
                            _quote.value = QuoteState(error = result.message)
                            // Si algún producto se agotó mientras tanto, se saca del carrito y se avisa
                            if (result.code == "CART_CHANGED" && result.unavailableProductIds.isNotEmpty()) {
                                app.cartRepository.remove(result.unavailableProductIds)
                                Toasts.error("Sacamos de tu carrito productos que ya no están disponibles")
                            }
                        }
                    }
                }
        }
    }

    private fun lines(items: List<CartItemEntity>) = items.map { CartLineRequest(it.productId, it.quantity) }

    private fun delivery(place: DeliveryPlace) =
        if (place.addressId != null) DeliveryRequest(addressId = place.addressId)
        else DeliveryRequest(line = place.line, details = place.details, lat = place.lat, lng = place.lng)

    fun selectAddress(address: AddressDto) {
        viewModelScope.launch { app.addressRepository.select(address) }
    }

    fun setQuantity(productId: Int, quantity: Int) {
        viewModelScope.launch { app.cartRepository.setQuantity(productId, quantity) }
    }

    fun setNotes(value: String) {
        _notes.value = value.take(200)
    }

    fun setTip(value: Int) {
        _tip.value = value
        _customTip.value = ""
    }

    // Solo números y nunca más que el máximo: si escribe 20 000, el campo se queda en 10 000 (y la pantalla avisa)
    fun setCustomTip(value: String) {
        val digits = value.filter(Char::isDigit).trimStart('0').take(6)
        _customTip.value = if ((digits.toIntOrNull() ?: 0) > MAX_TIP) MAX_TIP.toString() else digits
    }

    fun retryQuote() {
        requote.value = requote.value + 1
    }

    // Al corregir un campo, su error se quita (si no, el aviso viejo queda aunque el dato ya esté bien)
    fun updatePayment(field: String?, transform: (PaymentForm) -> PaymentForm) {
        _payment.update(transform)
        if (field != null) _errors.update { it - field }
    }

    fun useDemoCard() {
        _payment.update { it.copy(cardNumber = CardGateway.DEMO_CARD, cardExpiry = "12/30", cardCvc = "123", cardName = "Cliente Demo") }
        _errors.value = emptyMap()
    }

    fun placeOrder() {
        val quote = _quote.value.quote ?: return
        val items = cart.value
        val place = place.value ?: return
        if (items.isEmpty() || _placing.value || _quote.value.loading) return
        val form = _payment.value
        _formError.value = null

        val validation = validate(form)
        _errors.value = validation
        if (validation.isNotEmpty()) return

        viewModelScope.launch {
            _placing.value = true
            try {
                val payment = when (form.method) {
                    PaymentMethod.CARD -> {
                        val token = try {
                            CardGateway.tokenize(CardGateway.CardInput(form.cardNumber, form.cardExpiry, form.cardCvc, form.cardName))
                        } catch (e: CardGateway.DeclinedException) {
                            _formError.value = e.message
                            return@launch
                        }
                        PaymentRequest(method = "card", cardToken = token.token, cardBrand = token.brand.apiName, cardLast4 = token.last4)
                    }
                    PaymentMethod.SINPE -> PaymentRequest(method = "sinpe", sinpeReference = form.sinpeReference.trim())
                    // Si el total subió (por ejemplo, con la propina) y el monto elegido ya no alcanza, se paga el monto exacto
                    PaymentMethod.CASH -> PaymentRequest(method = "cash", cashChangeFor = form.cashFor?.takeIf { it >= quote.total })
                }
                val tip = (_customTip.value.takeIf { it.isNotEmpty() }?.toIntOrNull()?.coerceIn(0, MAX_TIP)) ?: _tip.value
                val request = CreateOrderRequest(
                    restaurantId = items.first().restaurantId,
                    items = lines(items),
                    delivery = delivery(place),
                    tip = tip,
                    notes = _notes.value.trim().ifBlank { null },
                    payment = payment,
                    expectedTotal = quote.total
                )
                when (val result = app.orderRepository.create(request)) {
                    is ApiResult.Ok -> {
                        app.cartRepository.clear()
                        placedChannel.send(result.data.id)
                    }
                    is ApiResult.Failure -> when (result.code) {
                        "TOTAL_CHANGED" -> {
                            retryQuote()
                            _formError.value = "El total de tu pedido cambió. Revisalo y confirmá de nuevo."
                        }
                        "CART_CHANGED" -> {
                            retryQuote()
                            _formError.value = result.message
                        }
                        else -> _formError.value = result.message.ifBlank { "No pudimos hacer tu pedido" }
                    }
                }
            } finally {
                _placing.value = false
            }
        }
    }

    private fun validate(form: PaymentForm): Map<String, String> = when (form.method) {
        PaymentMethod.CARD -> CardGateway.validate(CardGateway.CardInput(form.cardNumber, form.cardExpiry, form.cardCvc, form.cardName))
        PaymentMethod.SINPE ->
            if (Regex("^[A-Za-z0-9-]{4,30}$").matches(form.sinpeReference.trim())) emptyMap()
            else mapOf("sinpe" to "Escribí el número de comprobante del SINPE")
        PaymentMethod.CASH -> emptyMap()
    }
}
