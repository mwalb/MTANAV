package tz.mtanav.util

import kotlinx.browser.window
import org.w3c.dom.events.Event

actual fun readInitialBrowserPath(): String? = try {
    window.location.pathname
} catch (_: Throwable) {
    null
}

actual fun pushBrowserRoute(path: String) {
    try {
        if (window.location.pathname != path) {
            window.history.pushState(null, "", path)
        }
    } catch (_: Throwable) {
        // Ignore history API restrictions
    }
}

actual fun observeBrowserPopState(onPathChanged: (String) -> Unit): () -> Unit {
    val listener: (Event) -> Unit = {
        try {
            onPathChanged(window.location.pathname)
        } catch (_: Throwable) {
            // Ignore
        }
    }
    window.addEventListener("popstate", listener)
    return { window.removeEventListener("popstate", listener) }
}
