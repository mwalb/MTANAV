package tz.mtanav.ui.map

import kotlinx.browser.window

actual class LocationNavigator {
    actual fun launchGoogleMapsNavigation(latitude: Double, longitude: Double, businessName: String) {
        val url = "https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude"
        window.open(url, "_blank")
    }

    actual fun openPhoneCall(phoneNumber: String) {
        val cleanNumber = phoneNumber.replace(" ", "").replace("-", "")
        window.open("tel:$cleanNumber", "_self")
    }

    actual fun openWhatsApp(phoneNumber: String, message: String) {
        val cleanNumber = phoneNumber.replace("+", "").replace(" ", "").replace("-", "")
        val encodedMsg = encodeUri(message)
        val url = "https://wa.me/$cleanNumber?text=$encodedMsg"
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
        js("""
            if (navigator && navigator.geolocation) {
                navigator.geolocation.getCurrentPosition(
                    function(position) {
                        onSuccess(position.coords.latitude, position.coords.longitude);
                    },
                    function(error) {
                        var msg = "Failed to fetch GPS location";
                        if (error.code === 1) msg = "Location permission denied";
                        else if (error.code === 2) msg = "Location position unavailable";
                        else if (error.code === 3) msg = "Location request timed out";
                        onError(msg);
                    },
                    { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
                );
            } else {
                onError("Geolocation is not supported by your browser");
            }
        """)
    }

    private fun encodeUri(s: String): String = s.map { c ->
        if (c.isLetterOrDigit() || c in ".-_~") c.toString()
        else "%" + c.code.toString(16).padStart(2, '0').uppercase()
    }.joinToString("")
}
