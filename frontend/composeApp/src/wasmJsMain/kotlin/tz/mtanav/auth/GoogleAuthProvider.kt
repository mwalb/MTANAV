package tz.mtanav.auth

actual fun hasNativeGoogleOAuthConfig(): Boolean = false

actual fun launchGoogleSignIn(
    onSuccess: (GoogleAuthCredential) -> Unit,
    onError: (String) -> Unit
) {
    onError("GOOGLE_CONFIG_MISSING")
}
