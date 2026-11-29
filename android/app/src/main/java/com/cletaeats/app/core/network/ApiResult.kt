package com.cletaeats.app.core.network

import com.cletaeats.app.core.utils.DeviceNetwork
import com.cletaeats.app.data.remote.dto.ApiErrorResponse
import com.google.gson.Gson
import retrofit2.Response
import java.io.IOException
import java.io.InterruptedIOException

/**
 * Resultado de una llamada a la API. Los errores traen el mensaje en español que manda el backend,
 * su código (por ejemplo TOTAL_CHANGED) y los errores por campo de los formularios.
 */
sealed class ApiResult<out T> {
    data class Ok<out T>(val data: T) : ApiResult<T>()
    data class Failure(
        val message: String,
        val code: String? = null,
        val fields: Map<String, String> = emptyMap(),
        val status: Int? = null,
        val unavailableProductIds: List<Int> = emptyList()
    ) : ApiResult<Nothing>()
}

const val NO_CONNECTION = "Sin conexión a internet. Revisá tu Wi-Fi o tus datos."
const val SERVER_UNREACHABLE = "El servidor no responde. Intentá de nuevo en un momento."

suspend fun <T> apiCall(block: suspend () -> Response<T>): ApiResult<T> = try {
    val response = block()
    val body = response.body()
    when {
        response.isSuccessful && body != null -> ApiResult.Ok(body)
        // 204 sin contenido (por ejemplo, al borrar)
        response.isSuccessful -> {
            @Suppress("UNCHECKED_CAST")
            ApiResult.Ok(Unit as T)
        }
        else -> response.toFailure()
    }
} catch (e: IOException) {
    // Sin internet en el celular, o el servidor no contesta (caído o lento: InterruptedIOException es el timeout)
    val offline = e !is InterruptedIOException && !DeviceNetwork.isOnline()
    ApiResult.Failure(if (offline) NO_CONNECTION else SERVER_UNREACHABLE)
}

private fun Response<*>.toFailure(): ApiResult.Failure {
    val raw = try { errorBody()?.string() } catch (e: IOException) { null }
    val parsed = raw?.let { runCatching { Gson().fromJson(it, ApiErrorResponse::class.java) }.getOrNull() }
    val message = parsed?.error?.takeIf { it.isNotBlank() } ?: when (code()) {
        403 -> "Tu cuenta no tiene acceso"
        404 -> "No lo encontramos"
        429 -> "Demasiados intentos. Esperá unos minutos."
        in 500..599 -> "Error en el servidor. Intentá más tarde."
        else -> "No se pudo completar la acción (${code()})"
    }
    return ApiResult.Failure(message, parsed?.code, parsed?.fields ?: emptyMap(), code(), parsed?.unavailableProductIds ?: emptyList())
}
