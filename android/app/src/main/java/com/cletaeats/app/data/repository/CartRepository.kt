package com.cletaeats.app.data.repository

import com.cletaeats.app.data.local.dao.CartDao
import com.cletaeats.app.data.local.entities.CartItemEntity
import kotlinx.coroutines.flow.Flow

/**
 * Carrito local (Room). Es de un solo restaurante, como en Uber Eats: si se agrega algo de otro,
 * la pantalla pregunta antes de empezar un carrito nuevo.
 */
class CartRepository(private val dao: CartDao) {

    val items: Flow<List<CartItemEntity>> = dao.observe()

    sealed class AddResult {
        object Added : AddResult()
        /** El carrito tiene productos de otro restaurante */
        data class OtherRestaurant(val currentRestaurant: String) : AddResult()
    }

    suspend fun add(item: CartItemEntity): AddResult {
        val current = dao.all()
        val other = current.firstOrNull { it.restaurantId != item.restaurantId }
        if (other != null) return AddResult.OtherRestaurant(other.restaurantName)
        val existing = current.firstOrNull { it.productId == item.productId }
        if (existing != null) {
            dao.setQuantity(item.productId, (existing.quantity + 1).coerceAtMost(MAX_PER_PRODUCT))
        } else {
            dao.upsert(item.copy(quantity = 1))
        }
        return AddResult.Added
    }

    /** Vacía el carrito y deja solo este producto (después de confirmar el cambio de restaurante). */
    suspend fun startWith(item: CartItemEntity) {
        dao.clear()
        dao.upsert(item.copy(quantity = 1))
    }

    /** "Pedir de nuevo": el carrito queda con los productos de un pedido anterior. */
    suspend fun replaceWith(items: List<CartItemEntity>) {
        dao.clear()
        items.forEachIndexed { index, item ->
            dao.upsert(item.copy(quantity = item.quantity.coerceIn(1, MAX_PER_PRODUCT), addedAt = item.addedAt + index))
        }
    }

    suspend fun setQuantity(productId: Int, quantity: Int) {
        if (quantity <= 0) dao.remove(productId) else dao.setQuantity(productId, quantity.coerceAtMost(MAX_PER_PRODUCT))
    }

    suspend fun remove(productIds: Collection<Int>) = productIds.forEach { dao.remove(it) }

    suspend fun clear() = dao.clear()

    companion object {
        const val MAX_PER_PRODUCT = 20   // mismo límite que el servidor
    }
}
