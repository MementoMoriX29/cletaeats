package com.cletaeats.app.data.remote.dto

import com.google.gson.annotations.SerializedName

// Modo repartidor (/courier/*). Es la misma cuenta con la que se pide comida.

// POST /me/courier-application
data class CourierApplicationRequest(
    @SerializedName("national_id") val nationalId: String,
    val vehicle: String                 // "bicicleta" | "scooter" | "moto"
)

data class CourierApplicationResponse(
    val user: UserDto,
    val message: String
)

// PUT /courier/availability
data class AvailabilityRequest(val online: Boolean)

// POST /courier/location
data class LocationRequest(val lat: Double, val lng: Double)

data class RatingSummaryDto(val average: Double, val count: Int)

data class CourierAccountDto(
    val id: Int,
    val name: String,
    val email: String,
    val phone: String?,
    val status: String,                 // "pending" | "active" | "rejected" | "suspended"
    val vehicle: String,
    val availability: String,           // "offline" | "available" | "busy"
    @SerializedName("warnings_count") val warningsCount: Int,
    val rating: RatingSummaryDto
)

data class PeriodDto(val earnings: Int, val deliveries: Int)

data class EarningsSummaryDto(val today: PeriodDto, val week: PeriodDto, val total: PeriodDto)

// El pedido como lo ve el repartidor: sin el desglose del cliente, con lo que gana y lo que cobra
data class CourierPricingDto(
    val total: Int,
    @SerializedName("delivery_fee") val deliveryFee: Int,
    val tip: Int
)

data class CourierPaymentDto(
    val method: String,                 // "card" | "sinpe" | "cash"
    val status: String,
    @SerializedName("cash_change_for") val cashChangeFor: Int?
)

data class CourierDeliveryDto(
    val line: String,
    val details: String?,
    val lat: Double?,
    val lng: Double?
)

data class CourierClientDto(val name: String, val phone: String?)

data class CourierOrderDto(
    val id: Int,
    val status: String,                 // accepted, ready, picked_up, delivered, cancelled
    @SerializedName("accepted_at") val acceptedAt: String?,
    @SerializedName("prep_minutes") val prepMinutes: Int?,
    val notes: String?,
    val restaurant: OrderRestaurantDto,
    val items: List<OrderItemDto>,
    val pricing: CourierPricingDto,
    val payment: CourierPaymentDto,
    val delivery: CourierDeliveryDto?,
    val client: CourierClientDto,
    val earnings: Int?
)

// GET /courier/me: todo lo de la pantalla principal en una sola llamada
data class CourierDashboardDto(
    val profile: CourierAccountDto,
    @SerializedName("active_order") val activeOrder: CourierOrderDto?,
    val summary: EarningsSummaryDto
)

data class OfferRestaurantDto(
    val id: Int,
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double
)

// Pedido sin repartidor. La dirección exacta del cliente se ve recién después de aceptar.
data class OfferDto(
    val id: Int,
    val ready: Boolean,
    val restaurant: OfferRestaurantDto,
    @SerializedName("pickup_km") val pickupKm: Double?,
    @SerializedName("dropoff_km") val dropoffKm: Double,
    val earnings: Int,
    val tip: Int,
    @SerializedName("item_count") val itemCount: Int,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("cash_to_collect") val cashToCollect: Int?,
    @SerializedName("ready_estimate") val readyEstimate: String?
)

data class OffersResponse(val availability: String, val offers: List<OfferDto>)

data class CourierHistoryItemDto(
    val id: Int,
    val status: String,
    @SerializedName("restaurant_name") val restaurantName: String,
    @SerializedName("distance_km") val distanceKm: Double,
    val earnings: Int,
    val tip: Int,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("delivered_at") val deliveredAt: String?,
    @SerializedName("cancelled_at") val cancelledAt: String?,
    @SerializedName("courier_stars") val courierStars: Int?
)
