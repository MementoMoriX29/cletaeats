package com.cletaeats.app.data.repository

import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.core.network.apiCall
import com.cletaeats.app.data.remote.api.CourierApiService
import com.cletaeats.app.data.remote.dto.AvailabilityRequest
import com.cletaeats.app.data.remote.dto.CourierAccountDto
import com.cletaeats.app.data.remote.dto.CourierApplicationRequest
import com.cletaeats.app.data.remote.dto.CourierApplicationResponse
import com.cletaeats.app.data.remote.dto.CourierDashboardDto
import com.cletaeats.app.data.remote.dto.CourierHistoryItemDto
import com.cletaeats.app.data.remote.dto.CourierOrderDto
import com.cletaeats.app.data.remote.dto.LocationRequest
import com.cletaeats.app.data.remote.dto.OffersResponse

// Modo repartidor: solicitud, conectarse, pedidos disponibles, la entrega en curso y las ganancias.
class CourierRepository(private val api: CourierApiService) {
    suspend fun apply(nationalId: String, vehicle: String): ApiResult<CourierApplicationResponse> =
        apiCall { api.apply(CourierApplicationRequest(nationalId.trim(), vehicle)) }

    suspend fun dashboard(): ApiResult<CourierDashboardDto> = apiCall { api.dashboard() }
    suspend fun setOnline(online: Boolean): ApiResult<CourierAccountDto> = apiCall { api.setAvailability(AvailabilityRequest(online)) }
    suspend fun offers(): ApiResult<OffersResponse> = apiCall { api.offers() }
    suspend fun sendLocation(lat: Double, lng: Double): ApiResult<Unit> = apiCall { api.sendLocation(LocationRequest(lat, lng)) }
    suspend fun history(): ApiResult<List<CourierHistoryItemDto>> = apiCall { api.history() }
    suspend fun claim(orderId: Int): ApiResult<CourierOrderDto> = apiCall { api.claim(orderId) }
    suspend fun pickup(orderId: Int): ApiResult<CourierOrderDto> = apiCall { api.pickup(orderId) }
    suspend fun deliver(orderId: Int): ApiResult<CourierOrderDto> = apiCall { api.deliver(orderId) }
}
