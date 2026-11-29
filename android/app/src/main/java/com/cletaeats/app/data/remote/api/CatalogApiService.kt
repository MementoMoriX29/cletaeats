package com.cletaeats.app.data.remote.api

import com.cletaeats.app.data.remote.dto.CategoryDto
import com.cletaeats.app.data.remote.dto.RestaurantDetailDto
import com.cletaeats.app.data.remote.dto.RestaurantDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

// Catálogo público. lat y lng son la dirección de entrega: con ellas el servidor calcula envío y tiempo.
interface CatalogApiService {
    @GET("restaurants")
    suspend fun restaurants(
        @Query("search") search: String?,
        @Query("category") category: String?,
        @Query("lat") lat: Double?,
        @Query("lng") lng: Double?
    ): Response<List<RestaurantDto>>

    @GET("restaurants/categories")
    suspend fun categories(): Response<List<CategoryDto>>

    @GET("restaurants/{id}")
    suspend fun restaurant(
        @Path("id") id: Int,
        @Query("lat") lat: Double?,
        @Query("lng") lng: Double?
    ): Response<RestaurantDetailDto>
}
