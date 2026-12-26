package tz.mtanav.util

expect fun readInitialBrowserPath(): String?
expect fun pushBrowserRoute(path: String)
expect fun observeBrowserPopState(onPathChanged: (String) -> Unit): () -> Unit
