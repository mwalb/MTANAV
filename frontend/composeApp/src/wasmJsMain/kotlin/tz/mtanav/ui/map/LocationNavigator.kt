package tz.mtanav.ui.map

import kotlinx.browser.window
import tz.mtanav.util.FormattingUtils

actual class LocationNavigator {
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
            encodeUri(query)
        }
        val url = "https://www.google.com/maps/dir/?api=1&destination=$destination"
        window.open(url, "_blank")
    }

    actual fun openPhoneCall(phoneNumber: String) {
        val clean = FormattingUtils.normalizePhoneDigits(phoneNumber)
        if (clean.isEmpty()) return
        window.open("tel:+$clean", "_self")
    }

    actual fun openWhatsApp(phoneNumber: String, message: String) {
        val clean = FormattingUtils.normalizePhoneDigits(phoneNumber)
        val encodedMsg = encodeUri(message)
        val url = if (clean.isNotEmpty()) {
            "https://wa.me/$clean?text=$encodedMsg"
        } else {
            "https://wa.me/?text=$encodedMsg"
        }
        window.open(url, "_blank")
    }

    actual fun openWebsite(url: String) {
        val formattedUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) "https://$url" else url
        window.open(formattedUrl, "_blank")
    }

    actual fun getCurrentLocation(
        onSuccess: (latitude: Double, longitude: Double) -> Unit,
        onError: (message: String) -> Unit
    ) {
        onSuccess(-6.8182, 39.2778)
    }

    actual fun reverseGeocode(
        latitude: Double,
        longitude: Double,
        onResult: (areaStreet: String?, city: String?) -> Unit
    ) {
        onResult("Kariakoo, Dar es Salaam", "Dar es Salaam")
    }

    private fun encodeUri(s: String): String = s.map { c ->
        if (c.isLetterOrDigit() || c in ".-_~") c.toString()
        else "%" + c.code.toString(16).padStart(2, '0').uppercase()
    }.joinToString("")
}
