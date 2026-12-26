package tz.mtanav.config

object ApiConfig {
    /**
     * Default Google Maps API Key for development.
     * Can be replaced or configured per build/environment.
     */
    const val GOOGLE_MAPS_API_KEY = "AIzaSyCDIXncEWLHfnmOoLBO8_P5ldPqk-GJCf4"

    /**
     * Optional Google OAuth 2.0 Web Client ID for "Continue with Google".
     * Can also be supplied at runtime via window.MTANAV_GOOGLE_CLIENT_ID or meta tag.
     */
    const val GOOGLE_CLIENT_ID = ""

    /**
     * Default initial camera position (Dar es Salaam, Tanzania).
     */
    const val DEFAULT_LATITUDE = -6.7924
    const val DEFAULT_LONGITUDE = 39.2083
    const val DEFAULT_ZOOM = 12f

    /**
     * Backend API Base URL.
     */
    fun getBaseUrl(): String {
        return "https://mtanav-3.fly.dev/api"
    }

    /**
     * Development logger helper for Map and API lifecycle events.
     */
    fun log(tag: String, message: String) {
        println("[$tag] $message")
    }
}
