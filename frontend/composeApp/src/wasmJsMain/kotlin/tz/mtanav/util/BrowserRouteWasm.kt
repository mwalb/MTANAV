package tz.mtanav.util

actual fun readInitialBrowserPath(): String? = null

actual fun pushBrowserRoute(path: String) {
    // No-op on WasmJS stub
}

actual fun observeBrowserPopState(onPathChanged: (String) -> Unit): () -> Unit = {}
