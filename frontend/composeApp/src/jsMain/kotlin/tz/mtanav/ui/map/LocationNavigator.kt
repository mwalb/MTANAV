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
        window.location.href = "tel:+$clean"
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

    actual fun reverseGeocode(
        latitude: Double,
        longitude: Double,
        onResult: (areaStreet: String?, city: String?) -> Unit
    ) {
        val deliver: (String?, String?) -> Unit = { area, city -> onResult(area, city) }
        js("""
            (function() {
                function pickParts(components) {
                    var route = '', sub = '', city = '';
                    for (var i = 0; i < components.length; i++) {
                        var c = components[i];
                        var types = c.types || [];
                        if (!route && types.indexOf('route') !== -1) route = c.long_name;
                        if (!sub && (types.indexOf('sublocality_level_1') !== -1 || types.indexOf('neighborhood') !== -1 || types.indexOf('sublocality') !== -1)) sub = c.long_name;
                        if (!city && (types.indexOf('locality') !== -1 || types.indexOf('administrative_area_level_1') !== -1)) city = c.long_name;
                    }
                    var parts = [];
                    if (route) parts.push(route);
                    if (sub && sub !== route) parts.push(sub);
                    return { area: parts.join(', '), city: city || null };
                }

                function fallbackNominatim() {
                    var url = 'https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=' + encodeURIComponent(latitude) + '&lon=' + encodeURIComponent(longitude) + '&accept-language=en';
                    fetch(url)
                        .then(function(r) { return r.json(); })
                        .then(function(data) {
                            var addr = (data && data.address) ? data.address : {};
                            var road = addr.road || addr.pedestrian || addr.residential || '';
                            var area = addr.suburb || addr.neighbourhood || addr.quarter || addr.city_district || '';
                            var city = addr.city || addr.town || addr.state || 'Dar es Salaam';
                            var parts = [];
                            if (road) parts.push(road);
                            if (area && area !== road) parts.push(area);
                            var combined = parts.join(', ');
                            if (!combined && data && data.display_name) {
                                combined = data.display_name.split(',').slice(0, 2).join(',').trim();
                            }
                            deliver(combined || null, city);
                        })
                        .catch(function() {
                            deliver(null, null);
                        });
                }

                try {
                    if (typeof google !== 'undefined' && google.maps && google.maps.Geocoder) {
                        var geocoder = new google.maps.Geocoder();
                        geocoder.geocode({ location: { lat: latitude, lng: longitude } }, function(results, status) {
                            if (status === 'OK' && results && results.length > 0) {
                                var parsed = pickParts(results[0].address_components || []);
                                var areaStr = parsed.area;
                                if (!areaStr && results[0].formatted_address) {
                                    areaStr = results[0].formatted_address.split(',').slice(0, 2).join(',').trim();
                                }
                                deliver(areaStr || null, parsed.city || 'Dar es Salaam');
                            } else {
                                fallbackNominatim();
                            }
                        });
                    } else {
                        fallbackNominatim();
                    }
                } catch (e) {
                    fallbackNominatim();
                }
            })();
        """)
    }

    private fun encodeUri(s: String): String = js("encodeURIComponent(s)") as String
}
