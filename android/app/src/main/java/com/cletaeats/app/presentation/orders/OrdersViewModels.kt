package com.cletaeats.app.presentation.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.cletaeats.app.CletaEatsApp
import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.core.utils.UiState
import com.cletaeats.app.data.local.entities.CartItemEntity
import com.cletaeats.app.data.remote.dto.IncidentRequest
import com.cletaeats.app.data.remote.dto.OrderDto
import com.cletaeats.app.data.remote.dto.OrderSummaryDto
import com.cletaeats.app.data.remote.dto.RatingRequest
import com.cletaeats.app.presentation.components.Toasts
import com.cletaeats.app.presentation.components.isActiveStatus
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Mis pedidos: los que están en curso arriba y el historial abajo. */
class OrdersViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CletaEatsApp

    private val _orders = MutableStateFlow<UiState<List<OrderSummaryDto>>>(UiState.Loading)
    val orders: StateFlow<UiState<List<OrderSummaryDto>>> = _orders.asStateFlow()

    /** Se llama cada vez que la pantalla se muestra (al volver de un pedido, por ejemplo). */
    fun load() {
        viewModelScope.launch {
            when (val result = app.orderRepository.mine()) {
                is ApiResult.Ok -> _orders.value = UiState.Success(result.data)
                // Si ya se mostraba la lista, un corte de red no la borra
                is ApiResult.Failure -> if (_orders.value !is UiState.Success) _orders.value = UiState.Error(result.message)
            }
        }
    }

    fun retry() {
        _orders.value = UiState.Loading
        load()
    }
}

/** Lo que vuelve del servidor al reportar un problema: errores por campo o un mensaje general. */
data class ReportState(val sending: Boolean = false, val fields: Map<String, String> = emptyMap(), val error: String? = null)

sealed class DetailEvent {
    /** Cierra la ventana abierta (cancelar o reportar) */
    object CloseSheet : DetailEvent()
    /** "Pedir de nuevo": abre el restaurante con el carrito armado */
    data class OpenRestaurant(val restaurantId: Int) : DetailEvent()
}

/**
 * Seguimiento de un pedido. Mientras está en curso se actualiza cada 5 segundos
 * (estado, hora estimada y ubicación del repartidor); al terminar deja de consultar.
 */
class OrderDetailViewModel(application: Application, savedStateHandle: SavedStateHandle) : AndroidViewModel(application) {
    private val app = application as CletaEatsApp
    private val orderId: Int = checkNotNull(savedStateHandle.get<Int>("orderId"))

    private val _order = MutableStateFlow<UiState<OrderDto>>(UiState.Loading)
    val order: StateFlow<UiState<OrderDto>> = _order.asStateFlow()

    private val _notFound = MutableStateFlow(false)
    val notFound: StateFlow<Boolean> = _notFound.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _report = MutableStateFlow(ReportState())
    val report: StateFlow<ReportState> = _report.asStateFlow()

    private val eventChannel = Channel<DetailEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            while (isActive) {
                load()
                val current = (_order.value as? UiState.Success)?.data
                if (_notFound.value || (current != null && !isActiveStatus(current.status))) break
                delay(POLL_MS)
            }
        }
    }

    fun retry() {
        _order.value = UiState.Loading
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        when (val result = app.orderRepository.get(orderId)) {
            is ApiResult.Ok -> _order.value = UiState.Success(result.data)
            is ApiResult.Failure -> {
                _notFound.value = result.status == 404
                // Si ya se mostraba el pedido, un corte de red no lo borra de la pantalla
                if (_order.value !is UiState.Success) _order.value = UiState.Error(result.message)
            }
        }
    }

    fun cancel() {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            when (val result = app.orderRepository.cancel(orderId, "Cancelado por el cliente")) {
                is ApiResult.Ok -> _order.value = UiState.Success(result.data)
                is ApiResult.Failure -> {
                    // Por ejemplo, el restaurante lo aceptó justo antes: se avisa y se actualiza
                    Toasts.error(result.message)
                    load()
                }
            }
            _busy.value = false
            eventChannel.send(DetailEvent.CloseSheet)
        }
    }

    fun rate(courierStars: Int, restaurantStars: Int, comment: String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            when (val result = app.orderRepository.rate(orderId, RatingRequest(courierStars, restaurantStars, comment.trim().ifBlank { null }))) {
                is ApiResult.Ok -> {
                    _order.value = UiState.Success(result.data)
                    Toasts.success("¡Gracias por calificar!")
                }
                is ApiResult.Failure -> Toasts.error(result.message)
            }
            _busy.value = false
        }
    }

    fun clearReport() {
        _report.value = ReportState()
    }

    fun report(reason: String, description: String) {
        if (_report.value.sending) return
        viewModelScope.launch {
            _report.value = ReportState(sending = true)
            when (val result = app.orderRepository.report(orderId, IncidentRequest(reason, description.trim()))) {
                is ApiResult.Ok -> {
                    _order.value = UiState.Success(result.data)
                    _report.value = ReportState()
                    Toasts.success("Recibimos tu reporte. Soporte lo va a revisar.")
                    eventChannel.send(DetailEvent.CloseSheet)
                }
                is ApiResult.Failure -> _report.value = ReportState(fields = result.fields, error = result.message)
            }
        }
    }

    /** Arma el carrito con los mismos productos y abre el restaurante. */
    fun orderAgain() {
        val order = (_order.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            app.cartRepository.replaceWith(order.items.map { item ->
                CartItemEntity(
                    productId = item.productId,
                    restaurantId = order.restaurant.id,
                    restaurantName = order.restaurant.name,
                    name = item.name,
                    unitPrice = item.unitPrice,
                    quantity = item.quantity
                )
            })
            eventChannel.send(DetailEvent.OpenRestaurant(order.restaurant.id))
        }
    }

    private companion object {
        const val POLL_MS = 5_000L
    }
}
