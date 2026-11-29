package com.cletaeats.app.data.repository

import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.core.network.apiCall
import com.cletaeats.app.data.remote.api.OrderApiService
import com.cletaeats.app.data.remote.dto.CancelRequest
import com.cletaeats.app.data.remote.dto.CreateOrderRequest
import com.cletaeats.app.data.remote.dto.IncidentRequest
import com.cletaeats.app.data.remote.dto.OrderDto
import com.cletaeats.app.data.remote.dto.OrderSummaryDto
import com.cletaeats.app.data.remote.dto.QuoteDto
import com.cletaeats.app.data.remote.dto.QuoteRequest
import com.cletaeats.app.data.remote.dto.RatingRequest

// Pedidos del cliente. Los montos los calcula siempre el servidor (cotización y creación).
class OrderRepository(private val api: OrderApiService) {
    suspend fun quote(request: QuoteRequest): ApiResult<QuoteDto> = apiCall { api.quote(request) }
    suspend fun create(request: CreateOrderRequest): ApiResult<OrderDto> = apiCall { api.create(request) }
    suspend fun mine(): ApiResult<List<OrderSummaryDto>> = apiCall { api.mine() }
    suspend fun get(id: Int): ApiResult<OrderDto> = apiCall { api.get(id) }
    suspend fun cancel(id: Int, reason: String?): ApiResult<OrderDto> = apiCall { api.cancel(id, CancelRequest(reason)) }
    suspend fun rate(id: Int, request: RatingRequest): ApiResult<OrderDto> = apiCall { api.rate(id, request) }
    suspend fun report(id: Int, request: IncidentRequest): ApiResult<OrderDto> = apiCall { api.report(id, request) }
}
