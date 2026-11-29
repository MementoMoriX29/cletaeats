package com.cletaeats.app.data.remote.api

import com.cletaeats.app.data.remote.dto.AvailabilityRequest
import com.cletaeats.app.data.remote.dto.CourierAccountDto
import com.cletaeats.app.data.remote.dto.CourierApplicationRequest
import com.cletaeats.app.data.remote.dto.CourierApplicationResponse
import com.cletaeats.app.data.remote.dto.CourierDashboardDto
import com.cletaeats.app.data.remote.dto.CourierHistoryItemDto
import com.cletaeats.app.data.remote.dto.CourierOrderDto
import com.cletaeats.app.data.remote.dto.LocationRequest
import com.cletaeats.app.data.remote.dto.OffersResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Modo repartidor. El servidor revisa en cada llamada que la cuenta tenga el perfil de repartidor activo.
interface CourierApiService {
    @POST("me/courier-application")
    suspend fun apply(@Body request: CourierApplicationRequest): Response<CourierApplicationResponse>

    @GET("courier/me")
    suspend fun dashboard(): Response<CourierDashboardDto>

    @PUT("courier/availability")
    suspend fun setAvailability(@Body request: AvailabilityRequest): Response<CourierAccountDto>

    @GET("courier/offers")
    suspend fun offers(): Response<OffersResponse>

    @POST("courier/location")
    suspend fun sendLocation(@Body request: LocationRequest): Response<Unit>

    @GET("courier/history")
    suspend fun history(): Response<List<CourierHistoryItemDto>>

    @POST("orders/{id}/claim")
    suspend fun claim(@Path("id") id: Int): Response<CourierOrderDto>

    @POST("orders/{id}/pickup")
    suspend fun pickup(@Path("id") id: Int): Response<CourierOrderDto>

    @POST("orders/{id}/deliver")
    suspend fun deliver(@Path("id") id: Int): Response<CourierOrderDto>
}
