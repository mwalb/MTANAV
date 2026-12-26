package tz.mtanav.ui.components

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.browser.window
import kotlinx.coroutines.await
import org.jetbrains.skia.Image as SkiaImage
import org.khronos.webgl.Int8Array
import org.khronos.webgl.get
import org.w3c.fetch.CORS
import org.w3c.fetch.RequestInit
import org.w3c.fetch.RequestMode

actual suspend fun loadNetworkImageBitmap(url: String): ImageBitmap? {
    return try {
        val response = window.fetch(url, RequestInit(mode = RequestMode.CORS)).await()
        if (!response.ok) return null
        val buffer = response.arrayBuffer().await()
        val int8 = Int8Array(buffer)
        val bytes = ByteArray(int8.length) { i -> int8[i] }
        if (bytes.isEmpty()) return null
        SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
    } catch (_: Throwable) {
        null
    }
}
