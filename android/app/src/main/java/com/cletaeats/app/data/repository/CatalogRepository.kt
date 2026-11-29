package com.cletaeats.app.data.repository

import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.core.network.apiCall
import com.cletaeats.app.core.session.DeliveryPlace
import com.cletaeats.app.data.remote.api.CatalogApiService
import com.cletaeats.app.data.remote.dto.CategoryDto
import com.cletaeats.app.data.remote.dto.RestaurantDetailDto
import com.cletaeats.app.data.remote.dto.RestaurantDto

// Restaurantes y menús. Siempre del servidor: precios, disponibilidad y horarios cambian.
class CatalogRepository(private val api: CatalogApiService) {

    suspend fun restaurants(search: String?, category: String?, place: DeliveryPlace?): ApiResult<List<RestaurantDto>> =
        apiCall { api.restaurants(search?.takeIf { it.isNotBlank() }, category, place?.lat, place?.lng) }

    suspend fun categories(): ApiResult<List<CategoryDto>> = apiCall { api.categories() }

    suspend fun restaurant(id: Int, place: DeliveryPlace?): ApiResult<RestaurantDetailDto> =
        apiCall { api.restaurant(id, place?.lat, place?.lng) }
}
