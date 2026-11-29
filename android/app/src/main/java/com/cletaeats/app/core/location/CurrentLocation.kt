package com.cletaeats.app.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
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
 * Ubicación actual del celular (una sola lectura). Devuelve null si no hay permiso, si la ubicación
 * del sistema está apagada o si no llega ninguna lectura en [TIMEOUT_MS].
 *
 * Con permiso de ubicación precisa se pide el GPS (alta precisión): la precisión "balanceada" depende
 * de Wi-Fi o datos y en el emulador, o con poca señal, no devuelve nada. Si la lectura falla,
 * se usa la última ubicación conocida.
 */
@SuppressLint("MissingPermission")
suspend fun currentLocation(context: Context): GeoPoint? {
    if (!hasLocationPermission(context)) return null
    val client = LocationServices.getFusedLocationProviderClient(context)
    val precise = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val priority = if (precise) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
    val fresh = withTimeoutOrNull(TIMEOUT_MS) { client.awaitCurrent(priority) }
    return fresh ?: client.awaitLast()
}

/** ¿La ubicación del sistema está encendida? Si está apagada, ninguna app la puede leer. */
fun isLocationEnabled(context: Context): Boolean {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return LocationManagerCompat.isLocationEnabled(manager)
}

private const val TIMEOUT_MS = 10_000L

@SuppressLint("MissingPermission")
private suspend fun FusedLocationProviderClient.awaitCurrent(priority: Int): GeoPoint? {
    val cancellation = CancellationTokenSource()
    return suspendCancellableCoroutine { continuation ->
        getCurrentLocation(priority, cancellation.token)
            .addOnSuccessListener { location ->
                if (continuation.isActive) continuation.resume(location?.let { GeoPoint(it.latitude, it.longitude) })
            }
            .addOnFailureListener {
                if (continuation.isActive) continuation.resume(null)
            }
        continuation.invokeOnCancellation { cancellation.cancel() }
    }
}

@SuppressLint("MissingPermission")
private suspend fun FusedLocationProviderClient.awaitLast(): GeoPoint? = suspendCancellableCoroutine { continuation ->
    lastLocation
        .addOnSuccessListener { location ->
            if (continuation.isActive) continuation.resume(location?.let { GeoPoint(it.latitude, it.longitude) })
        }
        .addOnFailureListener {
            if (continuation.isActive) continuation.resume(null)
        }
}
