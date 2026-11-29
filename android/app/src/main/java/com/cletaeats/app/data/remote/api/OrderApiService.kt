package com.cletaeats.app.data.remote.api

import com.cletaeats.app.data.remote.dto.CancelRequest
import com.cletaeats.app.data.remote.dto.CreateOrderRequest
import com.cletaeats.app.data.remote.dto.IncidentRequest
import com.cletaeats.app.data.remote.dto.OrderDto
import com.cletaeats.app.data.remote.dto.OrderSummaryDto
import com.cletaeats.app.data.remote.dto.QuoteDto
import com.cletaeats.app.data.remote.dto.QuoteRequest
import com.cletaeats.app.data.remote.dto.RatingRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

// Pedidos del cliente. El servidor revisa en cada llamada que el pedido sea de quien pregunta.
interface OrderApiService {
    @POST("orders/quote")
    suspend fun quote(@Body request: QuoteRequest): Response<QuoteDto>

    @POST("orders")
    suspend fun create(@Body request: CreateOrderRequest): Response<OrderDto>

    @GET("orders")
    suspend fun mine(): Response<List<OrderSummaryDto>>

    @GET("orders/{id}")
    suspend fun get(@Path("id") id: Int): Response<OrderDto>

    @POST("orders/{id}/cancel")
    suspend fun cancel(@Path("id") id: Int, @Body request: CancelRequest): Response<OrderDto>

    @POST("orders/{id}/rating")
    suspend fun rate(@Path("id") id: Int, @Body request: RatingRequest): Response<OrderDto>

    @POST("orders/{id}/incidents")
    suspend fun report(@Path("id") id: Int, @Body request: IncidentRequest): Response<OrderDto>
}
