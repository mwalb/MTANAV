package tz.mtanav.auth

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLScriptElement
import tz.mtanav.config.ApiConfig

private fun resolveGoogleClientId(): String {
    val winId = (js("window.MTANAV_GOOGLE_CLIENT_ID || ''") as? String)?.trim().orEmpty()
    if (winId.isNotEmpty()) return winId
    val metaContent = document.querySelector("meta[name='google-signin-client_id']")
        ?.getAttribute("content")
        ?.trim()
        .orEmpty()
    if (metaContent.isNotEmpty()) return metaContent
    return ApiConfig.GOOGLE_CLIENT_ID.trim()
}

actual fun hasNativeGoogleOAuthConfig(): Boolean = resolveGoogleClientId().isNotEmpty()

actual fun launchGoogleSignIn(
    onSuccess: (GoogleAuthCredential) -> Unit,
    onError: (String) -> Unit
) {
    val clientId = resolveGoogleClientId()
    if (clientId.isEmpty()) {
        onError("GOOGLE_CONFIG_MISSING")
        return
    }

    val deliverSuccess: (String, String?, String?, String?) -> Unit = { token, email, name, sub ->
        onSuccess(
            GoogleAuthCredential(
                idToken = null,
                accessToken = token,
                email = email,
                fullName = name,
                googleSub = sub
            )
        )
    }

    val deliverError: (String) -> Unit = { msg -> onError(msg) }

    val startOAuth: () -> Unit = {
        js("""
            try {
                if (!window.google || !window.google.accounts || !window.google.accounts.oauth2) {
                    deliverError("Google Sign-In failed to initialize.");
                } else {
                    var tokenClient = window.google.accounts.oauth2.initTokenClient({
                        client_id: clientId,
                        scope: 'openid email profile',
                        callback: function(resp) {
                            if (!resp || resp.error || !resp.access_token) {
                                deliverError((resp && resp.error_description) ? resp.error_description : "Google Sign-In was cancelled.");
                                return;
                            }
                            fetch('https://www.googleapis.com/oauth2/v3/userinfo', {
                                headers: { 'Authorization': 'Bearer ' + resp.access_token }
                            })
                            .then(function(r) { return r.json(); })
                            .then(function(info) {
                                deliverSuccess(resp.access_token, info.email || null, info.name || null, info.sub || null);
                            })
                            .catch(function() {
                                deliverSuccess(resp.access_token, null, null, null);
                            });
                        }
                    });
                    tokenClient.requestAccessToken();
                }
            } catch (e) {
                deliverError("Google Sign-In error: " + (e && e.message ? e.message : "unknown"));
            }
        """)
        Unit
    }

    val gsiLoaded = js("!!(window.google && window.google.accounts && window.google.accounts.oauth2)") as Boolean
    if (gsiLoaded) {
        startOAuth()
        return
    }

    val existing = document.getElementById("google-gsi-client")
    if (existing != null) {
        window.setTimeout({ startOAuth() }, 600)
        return
    }

    val script = (document.createElement("script") as HTMLScriptElement).apply {
        id = "google-gsi-client"
        src = "https://accounts.google.com/gsi/client"
        async = true
        defer = true
        onload = { startOAuth() }
        onerror = { _, _, _, _, _ -> onError("Could not load Google Sign-In script.") }
    }
    document.head?.appendChild(script)
}
