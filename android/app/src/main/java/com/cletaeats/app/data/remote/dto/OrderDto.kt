package com.cletaeats.app.data.remote.dto

import com.google.gson.annotations.SerializedName

// ── Cotizar y crear el pedido (POST /orders/quote y POST /orders) ──────────────
// El servidor calcula todos los montos: la app solo manda productos, cantidades, dirección y propina.

data class CartLineRequest(
    @SerializedName("product_id") val productId: Int,
    val quantity: Int
)

// Una dirección guardada (addressId) o un punto marcado en el momento (line, details, lat, lng).
// Gson no escribe los campos nulos, así que se manda solo la forma que corresponde.
data class DeliveryRequest(
    @SerializedName("address_id") val addressId: Int? = null,
    val line: String? = null,
    val details: String? = null,
    val lat: Double? = null,
    val lng: Double? = null
)

data class QuoteRequest(
    @SerializedName("restaurant_id") val restaurantId: Int,
    val items: List<CartLineRequest>,
    val delivery: DeliveryRequest,
    val tip: Int
)

data class QuoteRestaurantDto(
    val id: Int,
    val name: String,
    @SerializedName("is_open") val isOpen: Boolean,
    @SerializedName("sinpe_phone") val sinpePhone: String?
)

data class QuoteLineDto(
    @SerializedName("product_id") val productId: Int,
    val name: String,
    @SerializedName("unit_price") val unitPrice: Int,
    val quantity: Int,
    @SerializedName("line_total") val lineTotal: Int
)

data class QuoteDto(
    val restaurant: QuoteRestaurantDto,
    val items: List<QuoteLineDto>,
    @SerializedName("distance_km") val distanceKm: Double,
    @SerializedName("in_range") val inRange: Boolean? = null,
    val subtotal: Int,
    @SerializedName("iva_included") val ivaIncluded: Int,
    @SerializedName("delivery_fee") val deliveryFee: Int,
    @SerializedName("service_fee") val serviceFee: Int,
    val tip: Int,
    val total: Int,
    @SerializedName("is_holiday") val isHoliday: Boolean,
    @SerializedName("eta_min") val etaMin: Int,
    @SerializedName("eta_max") val etaMax: Int
)

// El número de la tarjeta nunca se manda: solo el token de la pasarela, la marca y los últimos 4 dígitos
data class PaymentRequest(
    val method: String,                                              // "card" | "sinpe" | "cash"
    @SerializedName("card_token") val cardToken: String? = null,
    @SerializedName("card_brand") val cardBrand: String? = null,
    @SerializedName("card_last4") val cardLast4: String? = null,
    @SerializedName("sinpe_reference") val sinpeReference: String? = null,
    @SerializedName("cash_change_for") val cashChangeFor: Int? = null
)

data class CreateOrderRequest(
    @SerializedName("restaurant_id") val restaurantId: Int,
    val items: List<CartLineRequest>,
    val delivery: DeliveryRequest,
    val tip: Int,
    val notes: String?,
    val payment: PaymentRequest,
    // Total que vio el cliente: si cambió (precio o envío), el servidor avisa en lugar de cobrar otro monto
    @SerializedName("expected_total") val expectedTotal: Int
)

// ── Pedido (GET /orders/{id}) ───────────────────────────────────────────────────

data class OrderRestaurantDto(
    val id: Int,
    val name: String,
    val address: String?,
    val lat: Double?,
    val lng: Double?,
    val phone: String?
)

data class OrderItemDto(
    @SerializedName("product_id") val productId: Int,
    val name: String,
    @SerializedName("unit_price") val unitPrice: Int,
    val quantity: Int,
    @SerializedName("line_total") val lineTotal: Int
)

data class PricingDto(
    val subtotal: Int,
    @SerializedName("iva_included") val ivaIncluded: Int,
    @SerializedName("delivery_fee") val deliveryFee: Int,
    @SerializedName("service_fee") val serviceFee: Int,
    val tip: Int,
    val total: Int
)

data class OrderPaymentDto(
    val method: String,
    val status: String,
    @SerializedName("card_brand") val cardBrand: String?,
    @SerializedName("card_last4") val cardLast4: String?,
    @SerializedName("sinpe_reference") val sinpeReference: String?,
    @SerializedName("cash_change_for") val cashChangeFor: Int?
)

data class OrderDeliveryDto(
    val line: String,
    val details: String?,
    val lat: Double,
    val lng: Double
)

data class CourierLocationDto(
    val lat: Double,
    val lng: Double,
    val at: String?
)

data class OrderCourierDto(
    val id: Int?,
    val name: String,
    val phone: String?,
    val vehicle: String?,
    val location: CourierLocationDto?
)

data class OrderRatingDto(
    @SerializedName("courier_stars") val courierStars: Int,
    @SerializedName("restaurant_stars") val restaurantStars: Int,
    val comment: String?
)

data class OrderIncidentDto(
    val id: Int,
    val reason: String,
    val description: String,
    val status: String,
    val resolution: String?
)

data class OrderDto(
    val id: Int,
    val status: String,                 // pending, accepted, ready, picked_up, delivered, cancelled
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("cancelled_by") val cancelledBy: String?,
    @SerializedName("cancel_reason") val cancelReason: String?,
    @SerializedName("estimated_arrival") val estimatedArrival: String?,
    val notes: String?,
    val restaurant: OrderRestaurantDto,
    val items: List<OrderItemDto>,
    val pricing: PricingDto,
    val payment: OrderPaymentDto,
    val delivery: OrderDeliveryDto?,
    val courier: OrderCourierDto?,
    val rating: OrderRatingDto?,
    val incidents: List<OrderIncidentDto>?
)

// ── Historial (GET /orders) ─────────────────────────────────────────────────────

data class OrderSummaryRestaurantDto(
    val id: Int,
    val name: String,
    val category: String,
    @SerializedName("image_url") val imageUrl: String?
)

data class OrderSummaryDto(
    val id: Int,
    val status: String,
    val total: Int,
    @SerializedName("created_at") val createdAt: String,
    val restaurant: OrderSummaryRestaurantDto,
    @SerializedName("item_count") val itemCount: Int,
    @SerializedName("items_summary") val itemsSummary: String?,
    val rated: Boolean
)

// ── Después de la entrega ───────────────────────────────────────────────────────

data class CancelRequest(val reason: String?)

data class RatingRequest(
    @SerializedName("courier_stars") val courierStars: Int,
    @SerializedName("restaurant_stars") val restaurantStars: Int,
    val comment: String?
)

data class IncidentRequest(
    val reason: String,      // late, missing_items, wrong_order, damaged, courier_behavior, other
    val description: String
)
