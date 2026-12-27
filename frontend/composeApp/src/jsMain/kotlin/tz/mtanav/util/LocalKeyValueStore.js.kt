package tz.mtanav.util

import kotlinx.browser.localStorage

actual object LocalKeyValueStore {
    actual fun getString(key: String): String? {
        return try {
            localStorage.getItem(key)
        } catch (_: Throwable) {
            null
        }
    }

    actual fun putString(key: String, value: String?) {
        try {
            if (value == null) {
                localStorage.removeItem(key)
            } else {
                localStorage.setItem(key, value)
            }
        } catch (_: Throwable) {
            // ignore storage quota or privacy-mode failures
        }
    }
}
