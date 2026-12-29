package com.example.location

import android.content.Context
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class WorldPlaceResult(
    val shortName: String,
    val displayName: String,
    val lat: Double,
    val lon: Double
)

object WorldGeocoder {

    private const val USER_AGENT = "BorrasonDeliveryApp/1.0"

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    suspend fun searchPlaces(
        context: Context,
        query: String,
        limit: Int = 6
    ): List<WorldPlaceResult> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()

        // 1. OpenStreetMap Nominatim (works worldwide for any country, city, district, street)
        val remote = runCatching {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?format=json&limit=$limit&accept-language=uz,en,ru&q=$encoded")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val arr = JSONArray(body)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                            val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                            val display = obj.optString("display_name").ifBlank { clean }
                            val name = obj.optString("name")
                                .ifBlank { display.substringBefore(",").trim() }
                                .ifBlank { clean }
                            add(WorldPlaceResult(name, display, lat, lon))
                        }
                    }
                } else {
                    emptyList()
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())

        if (remote.isNotEmpty()) return@withContext remote

        // 2. Fallback: Android Geocoder
        runCatching {
            val geocoder = Geocoder(context, Locale("uz", "UZ"))
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4000L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocationName(
                            clean,
                            limit,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(results: MutableList<android.location.Address>) {
                                    if (cont.isActive) cont.resume(results)
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(emptyList())
                                }
                            }
                        )
                    }
                }.orEmpty()
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(clean, limit).orEmpty()
            }
            addresses.map { a ->
                val line0 = a.getAddressLine(0).orEmpty().ifBlank { clean }
                val short = listOfNotNull(
                    a.subLocality?.takeIf { it.isNotBlank() },
                    a.locality?.takeIf { it.isNotBlank() },
                    a.subAdminArea?.takeIf { it.isNotBlank() },
                    a.adminArea?.takeIf { it.isNotBlank() },
                    a.countryName?.takeIf { it.isNotBlank() }
                ).firstOrNull() ?: line0.substringBefore(",").trim().ifBlank { clean }
                WorldPlaceResult(short, line0, a.latitude, a.longitude)
            }
        }.getOrDefault(emptyList())
    }

    suspend fun reverseGeocode(
        context: Context,
        lat: Double,
        lon: Double
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        // 1. Try Android native Geocoder first (fast)
        val native = runCatching {
            val geocoder = Geocoder(context, Locale("uz", "UZ"))
            val addr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(3500L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(
                            lat,
                            lon,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(results: MutableList<android.location.Address>) {
                                    if (cont.isActive) cont.resume(results.firstOrNull())
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        )
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
            if (addr != null) {
                val short = listOfNotNull(
                    addr.subLocality?.takeIf { it.isNotBlank() },
                    addr.locality?.takeIf { it.isNotBlank() },
                    addr.subAdminArea?.takeIf { it.isNotBlank() },
                    addr.adminArea?.takeIf { it.isNotBlank() },
                    addr.countryName?.takeIf { it.isNotBlank() }
                ).firstOrNull()
                val full = addr.getAddressLine(0)?.trim()?.takeIf { it.isNotBlank() }
                if (!short.isNullOrBlank() && !full.isNullOrBlank()) short to full else null
            } else {
                null
            }
        }.getOrNull()

        if (native != null) return@withContext native

        // 2. Fallback: OpenStreetMap Nominatim reverse lookup
        val remote = runCatching {
            val url = URL("https://nominatim.openstreetmap.org/reverse?format=json&lat=$lat&lon=$lon&zoom=14&accept-language=uz,en,ru")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val obj = JSONObject(body)
                    val display = obj.optString("display_name")
                    val addressObj = obj.optJSONObject("address")
                    val short = if (addressObj != null) {
                        listOf(
                            addressObj.optString("suburb"),
                            addressObj.optString("city_district"),
                            addressObj.optString("city"),
                            addressObj.optString("town"),
                            addressObj.optString("village"),
                            addressObj.optString("state"),
                            addressObj.optString("country")
                        ).firstOrNull { it.isNotBlank() }
                    } else null
                    val finalShort = short ?: display.substringBefore(",").trim().ifBlank { null }
                    if (!finalShort.isNullOrBlank() && display.isNotBlank()) {
                        finalShort to display
                    } else null
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

        if (remote != null) return@withContext remote

        val coords = String.format(Locale.US, "%.4f, %.4f", lat, lon)
        coords to "Koordinata: $coords"
    }
}
