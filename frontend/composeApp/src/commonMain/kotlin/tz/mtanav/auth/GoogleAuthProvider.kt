package tz.mtanav.auth

data class GoogleAuthCredential(
    val idToken: String? = null,
    val accessToken: String? = null,
    val email: String? = null,
    val fullName: String? = null,
    val googleSub: String? = null
)

expect fun hasNativeGoogleOAuthConfig(): Boolean

expect fun launchGoogleSignIn(
    onSuccess: (GoogleAuthCredential) -> Unit,
    onError: (String) -> Unit
)
