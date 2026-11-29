package com.cletaeats.app.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Punto en el mapa (grados decimales). */
data class GeoPoint(val lat: Double, val lng: Double)

/** Centro de Heredia: punto de partida del mapa, igual que en la web. */
val HEREDIA = GeoPoint(9.9985, -84.1172)

// Mismo rango que valida el servidor: por ahora solo se entrega en Costa Rica
fun GeoPoint.isInCostaRica(): Boolean = lat in 8.0..11.3 && lng in -86.0..-82.5

fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/**
 * Ubicación actual del celular (una sola lectura). Devuelve null si no hay permiso o si el GPS no responde.
 * La precisión "balanceada" alcanza para marcar una dirección y gasta menos batería.
 */
@SuppressLint("MissingPermission")
suspend fun currentLocation(context: Context): GeoPoint? {
    if (!hasLocationPermission(context)) return null
    val client = LocationServices.getFusedLocationProviderClient(context)
    val cancellation = CancellationTokenSource()
    return suspendCancellableCoroutine { continuation ->
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
            .addOnSuccessListener { location ->
                if (continuation.isActive) continuation.resume(location?.let { GeoPoint(it.latitude, it.longitude) })
            }
            .addOnFailureListener {
                if (continuation.isActive) continuation.resume(null)
            }
        continuation.invokeOnCancellation { cancellation.cancel() }
    }
}
