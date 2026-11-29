package com.cletaeats.app.data.remote.api

import com.cletaeats.app.data.remote.dto.AddressDto
import com.cletaeats.app.data.remote.dto.AddressRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface AddressApiService {
    @GET("me/addresses")
    suspend fun list(): Response<List<AddressDto>>

    @POST("me/addresses")
    suspend fun create(@Body request: AddressRequest): Response<AddressDto>

    @PUT("me/addresses/{id}")
    suspend fun update(@Path("id") id: Int, @Body request: AddressRequest): Response<AddressDto>

    @DELETE("me/addresses/{id}")
    suspend fun delete(@Path("id") id: Int): Response<Unit>
}
