package tz.mtanav.ui.map

expect class LocationNavigator {
    fun launchGoogleMapsNavigation(
        latitude: Double?,
        longitude: Double?,
        businessName: String,
        area: String? = null
    )
    fun openPhoneCall(phoneNumber: String)
    fun openWhatsApp(phoneNumber: String, message: String)
    fun openWebsite(url: String)
    fun getCurrentLocation(onSuccess: (latitude: Double, longitude: Double) -> Unit, onError: (message: String) -> Unit)
    fun reverseGeocode(latitude: Double, longitude: Double, onResult: (areaStreet: String?, city: String?) -> Unit)
}
