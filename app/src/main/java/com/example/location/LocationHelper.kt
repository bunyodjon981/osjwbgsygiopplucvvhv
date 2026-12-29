package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm.isLocationEnabled
            } else {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }
        }.getOrDefault(false)
    }

    fun openLocationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentAddress(
        context: Context,
        locale: Locale = Locale("uz", "UZ")
    ): Pair<String, String>? {
        if (!hasLocationPermission(context) || !isLocationEnabled(context)) return null

        return withContext(Dispatchers.IO) {
            val client = LocationServices.getFusedLocationProviderClient(context)

            // 1. Try fresh high-accuracy fix first with bounded timeout
            val freshLocation: Location? = withTimeoutOrNull(7500L) {
                suspendCancellableCoroutine { cont ->
                    val cts = CancellationTokenSource()
                    cont.invokeOnCancellation { cts.cancel() }
                    runCatching {
                        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                            .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }

            // 2. Fall back to balanced accuracy or last known location
            val location: Location? = freshLocation ?: withTimeoutOrNull(3500L) {
                suspendCancellableCoroutine { cont ->
                    runCatching {
                        client.lastLocation
                            .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }

            // 3. Last-resort direct LocationManager passive/network/GPS cache
            val resolvedLoc = location ?: readLegacyLastKnown(context) ?: return@withContext null

            reverseGeocode(context, resolvedLoc, locale)
        }
    }

    data class DetectedLocation(
        val label: String,
        val street: String,
        val lat: Double,
        val lon: Double
    )

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocationWithCoords(
        context: Context,
        locale: Locale = Locale("uz", "UZ")
    ): DetectedLocation? {
        if (!hasLocationPermission(context) || !isLocationEnabled(context)) return null
        return withContext(Dispatchers.IO) {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val freshLocation: Location? = withTimeoutOrNull(7500L) {
                suspendCancellableCoroutine { cont ->
                    val cts = CancellationTokenSource()
                    cont.invokeOnCancellation { cts.cancel() }
                    runCatching {
                        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                            .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            val location: Location? = freshLocation ?: withTimeoutOrNull(3500L) {
                suspendCancellableCoroutine { cont ->
                    runCatching {
                        client.lastLocation
                            .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            val resolvedLoc = location ?: readLegacyLastKnown(context) ?: return@withContext null
            val (label, street) = reverseGeocode(context, resolvedLoc, locale)
            DetectedLocation(label, street, resolvedLoc.latitude, resolvedLoc.longitude)
        }
    }

    @SuppressLint("MissingPermission")
    private fun readLegacyLastKnown(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    private suspend fun reverseGeocode(
        context: Context,
        loc: Location,
        locale: Locale
    ): Pair<String, String> {
        val geocoder = Geocoder(context, locale)
        val address: Address? = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4500L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(
                            loc.latitude,
                            loc.longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(addresses.firstOrNull())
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
                geocoder.getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()
            }
        }.getOrNull()

        if (address != null) {
            val shortLabel = listOfNotNull(
                address.subLocality?.takeIf { it.isNotBlank() },
                address.locality?.takeIf { it.isNotBlank() },
                address.subAdminArea?.takeIf { it.isNotBlank() },
                address.adminArea?.takeIf { it.isNotBlank() },
                address.countryName?.takeIf { it.isNotBlank() }
            ).firstOrNull() ?: String.format(Locale.US, "%.4f, %.4f", loc.latitude, loc.longitude)

            val fullStreet = buildString {
                val line0 = address.getAddressLine(0)?.trim()
                if (!line0.isNullOrBlank()) {
                    append(line0)
                } else {
                    val parts = listOfNotNull(
                        address.thoroughfare?.takeIf { it.isNotBlank() },
                        address.subThoroughfare?.takeIf { it.isNotBlank() },
                        address.locality?.takeIf { it.isNotBlank() },
                        address.countryName?.takeIf { it.isNotBlank() }
                    )
                    append(parts.joinToString(", ").ifBlank { shortLabel })
                }
            }
            return shortLabel to fullStreet
        }

        val coords = String.format(Locale.US, "%.4f, %.4f", loc.latitude, loc.longitude)
        return coords to "GPS: $coords"
    }
}
