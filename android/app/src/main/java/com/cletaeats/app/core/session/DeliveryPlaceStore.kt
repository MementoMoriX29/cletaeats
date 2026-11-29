package com.cletaeats.app.core.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.placeStore: DataStore<Preferences> by preferencesDataStore(name = "cletaeats_delivery_place")

/** Dónde entregar: una dirección guardada (addressId) o un punto marcado en el mapa. */
data class DeliveryPlace(
    val addressId: Int?,
    val label: String,
    val line: String,
    val details: String?,
    val lat: Double,
    val lng: Double
)

/**
 * Recuerda la dirección de entrega elegida, como el "Entregar en…" de las apps de delivery.
 * Con ella el catálogo muestra el envío y el tiempo estimado de cada restaurante.
 */
class DeliveryPlaceStore private constructor(private val context: Context) {

    private object Keys {
        val ADDRESS_ID = intPreferencesKey("address_id")
        val LABEL = stringPreferencesKey("label")
        val LINE = stringPreferencesKey("line")
        val DETAILS = stringPreferencesKey("details")
        val LAT = doublePreferencesKey("lat")
        val LNG = doublePreferencesKey("lng")
    }

    val place: Flow<DeliveryPlace?> = context.placeStore.data.map { prefs ->
        val lat = prefs[Keys.LAT]
        val lng = prefs[Keys.LNG]
        val line = prefs[Keys.LINE]
        if (lat == null || lng == null || line == null) null
        else DeliveryPlace(prefs[Keys.ADDRESS_ID], prefs[Keys.LABEL] ?: "Ubicación", line, prefs[Keys.DETAILS], lat, lng)
    }

    suspend fun save(place: DeliveryPlace) {
        context.placeStore.edit { prefs ->
            if (place.addressId != null) prefs[Keys.ADDRESS_ID] = place.addressId else prefs.remove(Keys.ADDRESS_ID)
            prefs[Keys.LABEL] = place.label
            prefs[Keys.LINE] = place.line
            if (place.details != null) prefs[Keys.DETAILS] = place.details else prefs.remove(Keys.DETAILS)
            prefs[Keys.LAT] = place.lat
            prefs[Keys.LNG] = place.lng
        }
    }

    // Al cerrar sesión o al entrar otra cuenta: la dirección guardada era de la cuenta anterior
    suspend fun clear() {
        context.placeStore.edit { it.clear() }
    }

    companion object {
        @Volatile private var INSTANCE: DeliveryPlaceStore? = null

        fun getInstance(context: Context): DeliveryPlaceStore =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: DeliveryPlaceStore(context.applicationContext).also { INSTANCE = it }
            }
    }
}
