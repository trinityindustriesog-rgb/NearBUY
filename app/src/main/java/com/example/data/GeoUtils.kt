package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.Timestamp
import kotlinx.coroutines.tasks.await
import java.text.DecimalFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    private const val EARTH_RADIUS_KM = 6371.0

    val MANUAL_LOCATION_PRESETS = listOf(
        GeoLocationState(6.9271, 79.8612, "Colombo City", false),
        GeoLocationState(7.2906, 80.6337, "Kandy Town", false),
        GeoLocationState(6.0535, 80.2210, "Galle Fort", false),
        GeoLocationState(9.6615, 80.0255, "Jaffna Center", false),
        GeoLocationState(37.4220, -122.0841, "Mountain View", false),
        GeoLocationState(51.5074, -0.1278, "Central London", false)
    )

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val a = sin(dLat / 2).pow(2) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val dLon = Math.toRadians(lon2 - lon1)
        val y = sin(dLon) * cos(rLat2)
        val x = cos(rLat1) * sin(rLat2) - sin(rLat1) * cos(rLat2) * cos(dLon)
        val brng = atan2(y, x) * 180.0 / PI
        return (brng + 360.0) % 360.0
    }

    fun formatDistance(distanceKm: Double): String {
        return if (distanceKm < 1.0) {
            val meters = (distanceKm * 1000).toInt().coerceAtLeast(10)
            "$meters m away"
        } else {
            val formatted = DecimalFormat("0.0").format(distanceKm)
            "$formatted km away"
        }
    }

    fun formatDistanceShort(distanceKm: Double): String {
        return if (distanceKm < 1.0) {
            "${(distanceKm * 1000).toInt().coerceAtLeast(10)} m"
        } else {
            "${DecimalFormat("0.0").format(distanceKm)} km"
        }
    }

    fun formatPrice(price: Double): String {
        return if (price % 1.0 == 0.0) {
            "Rs. ${String.format(Locale.US, "%,.0f", price)}"
        } else {
            "Rs. ${String.format(Locale.US, "%,.2f", price)}"
        }
    }

    fun formatRelativeTime(timestamp: Timestamp?): String {
        if (timestamp == null) return "Just now"
        val diffMs = (System.currentTimeMillis() - timestamp.toDate().time).coerceAtLeast(0L)
        val mins = diffMs / 60_000L
        val hours = mins / 60L
        val days = hours / 24L
        return when {
            mins < 1 -> "Updated just now"
            mins < 60 -> "Updated ${mins}m ago"
            hours < 24 -> "Updated ${hours}h ago"
            days == 1L -> "Updated yesterday"
            days < 30 -> "Updated ${days}d ago"
            else -> "Updated ${days / 30}mo ago"
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentGpsLocation(context: Context): GeoLocationState? {
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val tokenSource = CancellationTokenSource()
            val loc = client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
                .await()
                ?: client.lastLocation.await()
            loc?.let {
                GeoLocationState(
                    latitude = it.latitude,
                    longitude = it.longitude,
                    label = "Current GPS (${String.format(Locale.US, "%.3f", it.latitude)}, ${String.format(Locale.US, "%.3f", it.longitude)})",
                    isLiveGps = true
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    fun openGoogleMapsNavigation(context: Context, lat: Double, lng: Double, label: String) {
        val navUri = Uri.parse("google.navigation:q=$lat,$lng")
        val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webUri = Uri.parse(
            "https://www.google.com/maps/dir/?api=1&destination=$lat,$lng&destination_place_id=&q=${Uri.encode(label)}"
        )
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            if (navIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(navIntent)
            } else {
                context.startActivity(webIntent)
            }
        } catch (_: Exception) {
            try {
                context.startActivity(webIntent)
            } catch (_: Exception) {
                // No handler available
            }
        }
    }

    fun openDialer(context: Context, phone: String) {
        if (phone.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone.trim())}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // No dialer available
        }
    }
}
