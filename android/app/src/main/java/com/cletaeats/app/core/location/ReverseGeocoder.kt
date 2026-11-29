package com.cletaeats.app.core.location

import com.cletaeats.app.BuildConfig
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Dirección aproximada de un punto (geocodificación inversa con Nominatim, de OpenStreetMap), igual que la web.
 * Usa su propio cliente HTTP, sin el interceptor de sesión: el token de CletaEats nunca sale hacia otros servidores.
 * Política de Nominatim: máximo una consulta por segundo y un User-Agent que identifique la app.
 */
object ReverseGeocoder {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun lookup(point: GeoPoint): String? = withContext(Dispatchers.IO) {
        val url = "https://nominatim.openstreetmap.org/reverse".toHttpUrl().newBuilder()
            .addQueryParameter("format", "jsonv2")
            .addQueryParameter("lat", point.lat.toString())
            .addQueryParameter("lon", point.lng.toString())
            .addQueryParameter("zoom", "18")
            .addQueryParameter("addressdetails", "1")
            .addQueryParameter("accept-language", "es")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "CletaEats/${BuildConfig.VERSION_NAME} (Android)")
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val address = JsonParser.parseString(response.body?.string() ?: return@withContext null)
                    .asJsonObject.getAsJsonObject("address") ?: return@withContext null
                fun field(vararg keys: String) = keys.firstNotNullOfOrNull { key ->
                    address.get(key)?.takeIf { it.isJsonPrimitive }?.asString
                }
                // Calle, barrio y distrito o ciudad: lo que reconoce una persona de Costa Rica
                listOfNotNull(
                    field("road", "pedestrian"),
                    field("neighbourhood", "suburb", "quarter", "hamlet"),
                    field("village", "town", "city", "municipality", "county")
                ).distinct().joinToString(", ").ifBlank { null }
            }
        } catch (e: Exception) {
            null // sin conexión: la persona la escribe
        }
    }
}
