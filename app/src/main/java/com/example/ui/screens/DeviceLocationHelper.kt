package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.data.model.IndonesiaTimezone
import com.example.data.model.findNearestCityPreset
import com.example.data.model.formatCoordinate
import com.example.data.model.inferIndonesiaTimezone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedDeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String,
    val timezone: IndonesiaTimezone
)

@SuppressLint("MissingPermission")
suspend fun fetchCurrentDeviceLocation(
    context: Context,
    timeoutMillis: Long = 8_000L
): DetectedDeviceLocation? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val candidateProviders = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(LocationManager.FUSED_PROVIDER)
        }
        add(LocationManager.NETWORK_PROVIDER)
        add(LocationManager.GPS_PROVIDER)
    }.filter { provider -> runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false) }

    var resolved: Location? = null
    for (provider in candidateProviders) {
        resolved = withTimeoutOrNull(timeoutMillis / candidateProviders.size.coerceAtLeast(1)) {
            requestSingleLocation(context, lm, provider)
        }
        if (resolved != null) break
    }

    if (resolved == null) {
        val fallbackProviders = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        resolved = fallbackProviders
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .maxByOrNull { it.time }
    }

    val loc = resolved ?: return null
    val lat = loc.latitude
    val lng = loc.longitude
    val nearest = findNearestCityPreset(lat, lng, maxDistanceKm = 60.0)
    val tz = nearest?.timezone ?: inferIndonesiaTimezone(timezoneId = null, longitude = lng)
    val geocodedLabel = resolveAddressLabel(context, lat, lng)
    val label = when {
        !geocodedLabel.isNullOrBlank() -> geocodedLabel
        nearest != null -> "${nearest.name}, ${nearest.province}"
        else -> "${formatCoordinate(lat)}, ${formatCoordinate(lng)}"
    }
    return DetectedDeviceLocation(
        latitude = lat,
        longitude = lng,
        label = label,
        timezone = tz
    )
}

@SuppressLint("MissingPermission")
private suspend fun requestSingleLocation(
    context: Context,
    lm: LocationManager,
    provider: String
): Location? = suspendCancellableCoroutine { cont ->
    val cancellationSignal = CancellationSignal()
    cont.invokeOnCancellation { cancellationSignal.cancel() }
    val executor = ContextCompat.getMainExecutor(context)
    runCatching {
        LocationManagerCompat.getCurrentLocation(
            lm,
            provider,
            cancellationSignal,
            executor
        ) { location ->
            if (cont.isActive) cont.resume(location)
        }
    }.onFailure {
        if (cont.isActive) cont.resume(null)
    }
}

@Suppress("DEPRECATION")
private suspend fun resolveAddressLabel(
    context: Context,
    latitude: Double,
    longitude: Double
): String? = withContext(Dispatchers.IO) {
    if (!Geocoder.isPresent()) return@withContext null
    runCatching {
        val geocoder = Geocoder(context, Locale("id", "ID"))
        val addresses = geocoder.getFromLocation(latitude, longitude, 1)
        val first = addresses?.firstOrNull() ?: return@runCatching null
        val city = first.subAdminArea ?: first.locality ?: first.subLocality
        val province = first.adminArea ?: first.countryName
        listOfNotNull(city?.trim(), province?.trim())
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
            .ifBlank { null }
    }.getOrNull()
}
