package com.costosoitaliano.attendnace_costoso.gpscamera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.core.content.ContextCompat
import awaitNullable
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.*

data class LocationInfo(
    val address: String,
    val lat: Double,
    val lon: Double,
    val timeText: String,
    val gmtOffset: String
)

suspend fun resolveLocationInfo(ctx: Context): LocationInfo = withContext(Dispatchers.IO) {
    val fused = LocationServices.getFusedLocationProviderClient(ctx)

    val loc = try {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        ) {
            fused.awaitNullable(ctx)
        } else null
    } catch (_: SecurityException) {
        null
    }

    val lat = loc?.latitude ?: 0.0
    val lon = loc?.longitude ?: 0.0

    val geocoder = Geocoder(ctx, Locale.getDefault())
    val addr = try {
        geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()?.let { a ->
            buildString {
                append(a.subLocality ?: a.locality ?: "")
                if (!isEmpty()) append(", ")
                append(a.adminArea ?: "")
                append(", India")
            }
        } ?: "Unknown"
    } catch (e: Exception) { "Unknown" }

    val now = ZonedDateTime.now()
    val timeText = now.format(DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a"))
    val offset = ZoneId.systemDefault().rules.getOffset(now.toInstant()).id

    LocationInfo(address = addr, lat = lat, lon = lon, timeText = timeText, gmtOffset = offset)
}
