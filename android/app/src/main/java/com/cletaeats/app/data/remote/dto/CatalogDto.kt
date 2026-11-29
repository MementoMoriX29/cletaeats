package com.cletaeats.app.data.remote.dto

import com.google.gson.annotations.SerializedName

// Catálogo público (GET /restaurants, /restaurants/{id}, /restaurants/categories).
// Con lat y lng en la consulta, cada restaurante trae el envío y el tiempo estimado hasta esa dirección.

data class RatingDto(
    val average: Double = 0.0,
    val count: Int = 0
)

data class DeliveryEstimateDto(
    @SerializedName("distance_km") val distanceKm: Double,
    // Más allá del radio de entrega el restaurante se ve, pero no se puede pedir
    @SerializedName("in_range") val inRange: Boolean? = null,
    @SerializedName("delivery_fee") val deliveryFee: Int,
    @SerializedName("eta_min") val etaMin: Int,
    @SerializedName("eta_max") val etaMax: Int
)

data class RestaurantDto(
    val id: Int,
    val name: String,
    val category: String,
    val description: String?,
    val address: String,
    val lat: Double,
    val lng: Double,
    @SerializedName("image_url") val imageUrl: String?,
    @SerializedName("prep_minutes") val prepMinutes: Int,
    @SerializedName("is_open") val isOpen: Boolean,
    val rating: RatingDto?,
    val delivery: DeliveryEstimateDto?
)

data class ProductDto(
    val id: Int,
    val name: String,
    val description: String?,
    val price: Int,
    @SerializedName("image_url") val imageUrl: String?,
    val available: Boolean
)

data class MenuSectionDto(
    val name: String,
    val products: List<ProductDto>
)

data class RestaurantDetailDto(
    val id: Int,
    val name: String,
    val category: String,
    val description: String?,
    val address: String,
    val lat: Double,
    val lng: Double,
    @SerializedName("image_url") val imageUrl: String?,
    @SerializedName("prep_minutes") val prepMinutes: Int,
    @SerializedName("is_open") val isOpen: Boolean,
    val rating: RatingDto?,
    val delivery: DeliveryEstimateDto?,
    val menu: List<MenuSectionDto>
)

data class CategoryDto(
    val category: String,
    val restaurants: Int
)
