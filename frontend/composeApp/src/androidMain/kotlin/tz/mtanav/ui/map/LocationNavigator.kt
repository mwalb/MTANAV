package tz.mtanav.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import tz.mtanav.util.FormattingUtils

actual class LocationNavigator(private val context: Context) {
    actual fun launchGoogleMapsNavigation(
        latitude: Double?,
        longitude: Double?,
        businessName: String,
        area: String?
    ) {
        val hasValidCoords = latitude != null && longitude != null &&
            !latitude.isNaN() && !longitude.isNaN() &&
            !(latitude == 0.0 && longitude == 0.0) &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0
        val destination = if (hasValidCoords) {
            "$latitude,$longitude"
        } else {
            val query = listOfNotNull(
                businessName.takeIf { it.isNotBlank() },
                area?.takeIf { it.isNotBlank() }
            ).joinToString(", ")
            if (query.isBlank()) return
            Uri.encode(query)
        }
        val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$destination")
        val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage("com.google.android.apps.maps")
        }
        if (mapIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(mapIntent)
        } else {
            val browserIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(browserIntent)
        }
    }

    actual fun openPhoneCall(phoneNumber: String) {
        val clean = FormattingUtils.normalizePhoneDigits(phoneNumber)
        if (clean.isEmpty()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+$clean"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    actual fun openWhatsApp(phoneNumber: String, message: String) {
        val clean = FormattingUtils.normalizePhoneDigits(phoneNumber)
        val encodedMsg = Uri.encode(message)
        val url = if (clean.isNotEmpty()) {
            "https://wa.me/$clean?text=$encodedMsg"
        } else {
            "https://wa.me/?text=$encodedMsg"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    actual fun openWebsite(url: String) {
        val formattedUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) "https://$url" else url
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(formattedUrl))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    @SuppressLint("MissingPermission")
    actual fun getCurrentLocation(
        onSuccess: (latitude: Double, longitude: Double) -> Unit,
        onError: (message: String) -> Unit
    ) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) {
            onError("Location permission denied")
            return
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            onError("Location service unavailable")
            return
        }

        val providers = buildList {
            if (fineGranted) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        var best: Location? = null
        for (provider in providers) {
            try {
                val loc = lm.getLastKnownLocation(provider) ?: continue
                if (best == null || loc.time > best.time) {
                    best = loc
                }
            } catch (_: SecurityException) {
                onError("Location permission denied")
                return
            } catch (_: Exception) {
                // Skip unavailable provider
            }
        }

        if (best != null) {
            onSuccess(best.latitude, best.longitude)
            return
        }

        val activeProvider = when {
            fineGranted && lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }

        if (activeProvider == null) {
            onError("Location unavailable")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                lm.getCurrentLocation(activeProvider, null, ContextCompat.getMainExecutor(context)) { loc ->
                    if (loc != null) onSuccess(loc.latitude, loc.longitude)
                    else onError("Location unavailable")
                }
            } catch (_: Throwable) {
                onError("Location unavailable")
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(
                    activeProvider,
                    object : LocationListener {
                        override fun onLocationChanged(loc: Location) {
                            onSuccess(loc.latitude, loc.longitude)
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                        override fun onProviderEnabled(provider: String) {}
                        override fun onProviderDisabled(provider: String) { onError("Location unavailable") }
                    },
                    Looper.getMainLooper()
                )
            } catch (_: Throwable) {
                onError("Location unavailable")
            }
        }
    }

    actual fun reverseGeocode(
        latitude: Double,
        longitude: Double,
        onResult: (areaStreet: String?, city: String?) -> Unit
    ) {
        val mainHandler = android.os.Handler(Looper.getMainLooper())
        val geocoder = try {
            android.location.Geocoder(context, java.util.Locale.getDefault())
        } catch (_: Throwable) {
            mainHandler.post { onResult(null, null) }
            return
        }

        fun formatAddress(addr: android.location.Address?): Pair<String?, String?> {
            if (addr == null) return null to null
            val parts = listOfNotNull(
                addr.thoroughfare?.takeIf { it.isNotBlank() },
                (addr.subLocality ?: addr.featureName)?.takeIf { it.isNotBlank() }
            ).distinct()
            val area = parts.joinToString(", ").ifBlank {
                addr.getAddressLine(0)?.split(",")?.take(2)?.joinToString(",")?.trim()
            }
            val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea
            return area to city
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                    val (area, city) = formatAddress(addresses.firstOrNull())
                    mainHandler.post { onResult(area, city) }
                }
            } catch (_: Throwable) {
                mainHandler.post { onResult(null, null) }
            }
        } else {
            Thread {
                try {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                    val (area, city) = formatAddress(addresses?.firstOrNull())
                    mainHandler.post { onResult(area, city) }
                } catch (_: Throwable) {
                    mainHandler.post { onResult(null, null) }
                }
            }.start()
        }
    }
}
