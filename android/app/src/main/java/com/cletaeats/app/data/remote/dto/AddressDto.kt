package com.cletaeats.app.data.remote.dto

// Direcciones guardadas del cliente (GET/POST/DELETE /me/addresses)
data class AddressDto(
    val id: Int,
    val label: String,
    val line: String,
    val details: String?,
    val lat: Double,
    val lng: Double
)

data class AddressRequest(
    val label: String,
    val line: String,
    val details: String?,
    val lat: Double,
    val lng: Double
)
