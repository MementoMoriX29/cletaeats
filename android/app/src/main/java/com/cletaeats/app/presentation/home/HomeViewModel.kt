package com.cletaeats.app.presentation.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cletaeats.app.CletaEatsApp
import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.core.utils.ConnectivityObserver
import com.cletaeats.app.core.utils.UiState
import com.cletaeats.app.data.remote.dto.AddressDto
import com.cletaeats.app.data.remote.dto.CategoryDto
import com.cletaeats.app.data.remote.dto.RestaurantDto
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Inicio del cliente: restaurantes con el envío y el tiempo hasta la dirección elegida.
 * La lista se vuelve a pedir sola cuando cambia la dirección, la búsqueda o la categoría.
 */
@OptIn(FlowPreview::class)
class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CletaEatsApp

    val place = app.deliveryPlaceStore.place.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val addresses: StateFlow<List<AddressDto>?> = app.addressRepository.addresses
    val cart = app.cartRepository.items.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val isConnected = app.connectivityObserver.connectivityStatus
        .map { it == ConnectivityObserver.Status.Available }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private val _search = MutableStateFlow("")
    val search: StateFlow<String> = _search.asStateFlow()

    private val _category = MutableStateFlow<String?>(null)
    val category: StateFlow<String?> = _category.asStateFlow()

    private val _categories = MutableStateFlow<List<CategoryDto>>(emptyList())
    val categories: StateFlow<List<CategoryDto>> = _categories.asStateFlow()

    private val _restaurants = MutableStateFlow<UiState<List<RestaurantDto>>>(UiState.Loading)
    val restaurants: StateFlow<UiState<List<RestaurantDto>>> = _restaurants.asStateFlow()

    // Mientras llega la lista nueva se sigue viendo la anterior, un poco más clara (como la web)
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val reload = MutableStateFlow(0)

    init {
        loadCategories()
        // Con las direcciones guardadas se elige la de entrega (la primera, si no había una)
        viewModelScope.launch { app.addressRepository.refresh() }
        viewModelScope.launch {
            combine(app.deliveryPlaceStore.place, _search.debounce(300), _category, reload) { place, search, category, _ ->
                Triple(place, search, category)
            }.collectLatest { (place, search, category) ->
                if (_restaurants.value is UiState.Success) _refreshing.value = true else _restaurants.value = UiState.Loading
                _restaurants.value = when (val result = app.catalogRepository.restaurants(search, category, place)) {
                    is ApiResult.Ok -> UiState.Success(result.data)
                    is ApiResult.Failure -> UiState.Error(result.message)
                }
                _refreshing.value = false
            }
        }
    }

    private fun loadCategories() {
        viewModelScope.launch {
            (app.catalogRepository.categories() as? ApiResult.Ok)?.let { _categories.value = it.data }
        }
    }

    fun setSearch(value: String) {
        _search.value = value
    }

    // Tocar la categoría elegida la quita
    fun toggleCategory(value: String) {
        _category.value = if (_category.value == value) null else value
    }

    /** "Ver todos": sin búsqueda ni categoría. */
    fun showAll() {
        _search.value = ""
        _category.value = null
    }

    fun selectAddress(address: AddressDto) {
        viewModelScope.launch { app.addressRepository.select(address) }
    }

    fun setQuantity(productId: Int, quantity: Int) {
        viewModelScope.launch { app.cartRepository.setQuantity(productId, quantity) }
    }

    fun retry() {
        _restaurants.value = UiState.Loading
        if (_categories.value.isEmpty()) loadCategories()
        reload.value = reload.value + 1
    }
}
