package com.cletaeats.app.presentation.restaurant

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.cletaeats.app.CletaEatsApp
import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.core.utils.UiState
import com.cletaeats.app.data.local.entities.CartItemEntity
import com.cletaeats.app.data.remote.dto.ProductDto
import com.cletaeats.app.data.remote.dto.RestaurantDetailDto
import com.cletaeats.app.data.repository.CartRepository
import com.cletaeats.app.presentation.components.Toasts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Producto que espera confirmación para empezar un pedido nuevo (había productos de otro restaurante). */
data class PendingSwitch(val item: CartItemEntity, val currentRestaurant: String)

class RestaurantViewModel(application: Application, savedStateHandle: SavedStateHandle) : AndroidViewModel(application) {
    private val app = application as CletaEatsApp
    private val restaurantId: Int = checkNotNull(savedStateHandle.get<Int>("restaurantId"))

    val cart = app.cartRepository.items.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _restaurant = MutableStateFlow<UiState<RestaurantDetailDto>>(UiState.Loading)
    val restaurant: StateFlow<UiState<RestaurantDetailDto>> = _restaurant.asStateFlow()

    // 404: el restaurante ya no está (o no está aprobado); distinto de un corte de red
    private val _notFound = MutableStateFlow(false)
    val notFound: StateFlow<Boolean> = _notFound.asStateFlow()

    private val _pendingSwitch = MutableStateFlow<PendingSwitch?>(null)
    val pendingSwitch: StateFlow<PendingSwitch?> = _pendingSwitch.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            if (_restaurant.value !is UiState.Success) _restaurant.value = UiState.Loading
            val place = app.deliveryPlaceStore.place.first()
            when (val result = app.catalogRepository.restaurant(restaurantId, place)) {
                is ApiResult.Ok -> _restaurant.value = UiState.Success(result.data)
                is ApiResult.Failure -> {
                    _notFound.value = result.status == 404
                    _restaurant.value = UiState.Error(result.message)
                }
            }
        }
    }

    fun add(product: ProductDto) {
        val restaurant = (_restaurant.value as? UiState.Success)?.data ?: return
        val item = CartItemEntity(
            productId = product.id,
            restaurantId = restaurant.id,
            restaurantName = restaurant.name,
            name = product.name,
            unitPrice = product.price,
            quantity = 1,
            imageUrl = product.imageUrl
        )
        viewModelScope.launch {
            when (val result = app.cartRepository.add(item)) {
                is CartRepository.AddResult.OtherRestaurant -> _pendingSwitch.value = PendingSwitch(item, result.currentRestaurant)
                CartRepository.AddResult.Added -> Toasts.success("${product.name} en tu pedido", durationMs = 1500)
            }
        }
    }

    /** "Empezar nuevo": se vacía el carrito y queda este producto. */
    fun confirmSwitch() {
        val pending = _pendingSwitch.value ?: return
        _pendingSwitch.value = null
        viewModelScope.launch { app.cartRepository.startWith(pending.item) }
    }

    fun dismissSwitch() {
        _pendingSwitch.value = null
    }
}
