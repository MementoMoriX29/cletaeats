package com.cletaeats.app.data.repository

import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.core.network.apiCall
import com.cletaeats.app.core.session.DeliveryPlace
import com.cletaeats.app.core.session.DeliveryPlaceStore
import com.cletaeats.app.data.remote.api.AddressApiService
import com.cletaeats.app.data.remote.dto.AddressDto
import com.cletaeats.app.data.remote.dto.AddressRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

fun AddressDto.toPlace() = DeliveryPlace(id, label, line, details, lat, lng)

/**
 * Direcciones guardadas del cliente. Se guardan en memoria para que el inicio, el pago y la cuenta
 * muestren siempre la misma lista; cada cambio la actualiza.
 * Como en la web, la dirección de entrega siempre es una de las guardadas: si no hay una elegida
 * (o se borró), se usa la primera.
 */
class AddressRepository(private val api: AddressApiService, private val places: DeliveryPlaceStore) {

    private val _addresses = MutableStateFlow<List<AddressDto>?>(null)
    /** null mientras no se han cargado */
    val addresses: StateFlow<List<AddressDto>?> = _addresses.asStateFlow()

    suspend fun refresh(): ApiResult<List<AddressDto>> {
        val result = apiCall { api.list() }
        if (result is ApiResult.Ok) {
            _addresses.value = result.data
            syncPlace(result.data)
        }
        return result
    }

    suspend fun create(request: AddressRequest): ApiResult<AddressDto> {
        val result = apiCall { api.create(request) }
        if (result is ApiResult.Ok) _addresses.update { (it ?: emptyList()) + result.data }
        return result
    }

    suspend fun update(id: Int, request: AddressRequest): ApiResult<AddressDto> {
        val result = apiCall { api.update(id, request) }
        if (result is ApiResult.Ok) {
            _addresses.update { list -> list?.map { if (it.id == id) result.data else it } }
            // Si era la dirección de entrega, se actualiza también
            if (places.place.first()?.addressId == id) places.save(result.data.toPlace())
        }
        return result
    }

    suspend fun delete(id: Int): ApiResult<Unit> {
        val result = apiCall { api.delete(id) }
        if (result is ApiResult.Ok) {
            val remaining = (_addresses.value ?: emptyList()).filter { it.id != id }
            _addresses.value = remaining
            syncPlace(remaining)
        }
        return result
    }

    suspend fun select(address: AddressDto) = places.save(address.toPlace())

    suspend fun isSelected(id: Int): Boolean = places.place.first()?.addressId == id

    /** Deshacer un borrado: se vuelve a crear con los mismos datos, en el mismo lugar de la lista. */
    suspend fun restore(address: AddressDto, index: Int, wasSelected: Boolean): ApiResult<AddressDto> {
        val result = apiCall { api.create(AddressRequest(address.label, address.line, address.details, address.lat, address.lng)) }
        if (result is ApiResult.Ok) {
            _addresses.update { list ->
                val current = (list ?: emptyList()).toMutableList()
                current.add(index.coerceIn(0, current.size), result.data)
                current
            }
            if (wasSelected) places.save(result.data.toPlace())
        }
        return result
    }

    private suspend fun syncPlace(addresses: List<AddressDto>) {
        val current = places.place.first()
        if (current?.addressId != null && addresses.any { it.id == current.addressId }) return
        if (addresses.isNotEmpty()) places.save(addresses.first().toPlace()) else if (current != null) places.clear()
    }

    /** Al cerrar sesión o entrar con otra cuenta. */
    fun forget() {
        _addresses.value = null
    }
}
