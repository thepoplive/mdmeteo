package com.example.data.remote

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.AppLanguage
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class DeviceCoordinates(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val regionLabel: String,
)

class LocationTracker(private val context: Context) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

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

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(language: AppLanguage): DeviceCoordinates? {
        if (!hasLocationPermission()) return null

        val location = withTimeoutOrNull(8000L) {
            try {
                val cts = CancellationTokenSource()
                val fresh = fusedClient.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    cts.token
                ).await()
                fresh ?: fusedClient.lastLocation.await()
            } catch (_: Exception) {
                try {
                    fusedClient.lastLocation.await()
                } catch (_: Exception) {
                    null
                }
            }
        } ?: return null

        val (city, region) = resolvePlaceName(location.latitude, location.longitude, language)
        return DeviceCoordinates(
            latitude = location.latitude,
            longitude = location.longitude,
            cityName = city,
            regionLabel = region,
        )
    }

    suspend fun resolvePlaceName(
        latitude: Double,
        longitude: Double,
        language: AppLanguage,
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val defaultCity = if (language == AppLanguage.RU) "Моё местоположение" else "Current location"
        val defaultRegion = String.format(Locale.US, "%.2f°, %.2f°", latitude, longitude)
        if (!Geocoder.isPresent()) return@withContext defaultCity to defaultRegion
        val locale = if (language == AppLanguage.RU) Locale("ru") else Locale.ENGLISH
        val geocoder = Geocoder(context, locale)
        return@withContext try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                        val addr = addresses.firstOrNull()
                        val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: defaultCity
                        val region = listOfNotNull(addr?.adminArea, addr?.countryName)
                            .distinct()
                            .joinToString(", ")
                            .ifBlank { defaultRegion }
                        cont.resume(city to region)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val addr = geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: defaultCity
                val region = listOfNotNull(addr?.adminArea, addr?.countryName)
                    .distinct()
                    .joinToString(", ")
                    .ifBlank { defaultRegion }
                city to region
            }
        } catch (_: Exception) {
            defaultCity to defaultRegion
        }
    }
}
