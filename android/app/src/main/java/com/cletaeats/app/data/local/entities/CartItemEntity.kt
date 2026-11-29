package com.cletaeats.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Una línea del carrito, guardada en Room para que no se pierda al cerrar la app.
 * Como en las apps de delivery, el carrito es de un solo restaurante a la vez.
 * El precio guardado es solo para mostrar: el total real lo calcula el servidor al cotizar.
 */
@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val productId: Int,
    val restaurantId: Int,
    val restaurantName: String,
    val name: String,
    val unitPrice: Int,       // colones, IVA incluido
    val quantity: Int,
    val imageUrl: String? = null,
    val addedAt: Long = System.currentTimeMillis()   // para mostrarlas en el orden en que se agregaron
)
