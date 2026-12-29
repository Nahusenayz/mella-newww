package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class ResolvedPlace(
    val shortName: String,
    val fullLabel: String
)

class LocationHelper(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun isLocationEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun getFreshCoordinates(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        val current = suspendCancellableCoroutine { continuation ->
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        continuation.resume(location.latitude to location.longitude)
                    } else {
                        continuation.resume(null)
                    }
                }
                .addOnFailureListener {
                    continuation.resume(null)
                }
        }
        if (current != null) return current
        return suspendCancellableCoroutine { continuation ->
            client.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        continuation.resume(location.latitude to location.longitude)
                    } else {
                        continuation.resume(null)
                    }
                }
                .addOnFailureListener {
                    continuation.resume(null)
                }
        }
    }

    /**
     * Emits real-time location updates whenever the user moves meaningfully (>= 25m).
     * Automatically cleans up the FusedLocationProvider callback when collection stops.
     */
    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(intervalMs: Long = 10_000L): Flow<Pair<Double, Double>> = callbackFlow {
        if (!hasLocationPermission()) {
            close()
            return@callbackFlow
        }
        val client = LocationServices.getFusedLocationProviderClient(context)
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(5_000L)
            .setMinUpdateDistanceMeters(25f)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                trySend(loc.latitude to loc.longitude)
            }
        }
        try {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (_: SecurityException) {
            close()
            return@callbackFlow
        }
        awaitClose {
            client.removeLocationUpdates(callback)
        }
    }

    /**
     * Resolves a human-readable neighborhood or street name (e.g., "Kotebe", "Bole", "Africa Ave")
     * from real-time GPS coordinates using Android's built-in Geocoder across API 23-37+.
     */
    suspend fun reverseGeocodePlace(lat: Double, lng: Double): ResolvedPlace? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                try {
                    geocoder.getFromLocation(lat, lng, 1) { addresses ->
                        continuation.resume(addresses.firstOrNull())
                    }
                } catch (_: Exception) {
                    continuation.resume(null)
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                } catch (_: Exception) {
                    null
                }
            }
        }
        return address?.let { extractCleanPlace(it) }
    }

    private fun extractCleanPlace(addr: Address): ResolvedPlace? {
        val candidates = listOfNotNull(
            addr.subLocality?.takeIf { it.isNotBlank() },
            addr.thoroughfare?.takeIf { it.isNotBlank() && !it.all { c -> c.isDigit() || c == ' ' } },
            addr.featureName?.takeIf { it.isNotBlank() && it.length > 2 && !it.all { c -> c.isDigit() || c == '+' || c == '-' || c == ' ' } },
            addr.locality?.takeIf { it.isNotBlank() },
            addr.subAdminArea?.takeIf { it.isNotBlank() },
            addr.adminArea?.takeIf { it.isNotBlank() }
        )
        val shortName = candidates.firstOrNull() ?: return null
        val city = addr.locality?.takeIf { it.isNotBlank() && !it.equals(shortName, ignoreCase = true) }
            ?: addr.adminArea?.takeIf { it.isNotBlank() && !it.equals(shortName, ignoreCase = true) }
        val fullLabel = if (city != null) "$shortName, $city" else shortName
        return ResolvedPlace(shortName = shortName, fullLabel = fullLabel)
    }
}
