package tz.mtanav.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.browser.document
import org.jetbrains.skia.Image as SkiaImage
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.Image as HtmlImage
import org.w3c.files.FileReader
import org.w3c.files.get

@Composable
actual fun rememberPhotoPicker(
    onPhotoPicked: (PickedPhoto) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val currentOnPicked = rememberUpdatedState(onPhotoPicked)
    val currentOnError = rememberUpdatedState(onError)

    return {
        try {
            val input = document.createElement("input") as HTMLInputElement
            input.type = "file"
            input.accept = "image/*"
            input.style.display = "none"
            document.body?.appendChild(input)

            input.onchange = {
                val file = input.files?.get(0)
                if (file != null) {
                    val fileName = file.name.ifBlank { "photo.jpg" }
                    val reader = FileReader()
                    reader.onload = {
                        val rawDataUrl = reader.result as? String
                        if (rawDataUrl.isNullOrBlank()) {
                            currentOnError.value("Could not read selected image.")
                        } else {
                            compressImageDataUrl(
                                rawDataUrl = rawDataUrl,
                                maxDimension = 900,
                                quality = 0.72,
                                onComplete = { compressedUrl ->
                                    val approxBytes = ((compressedUrl.substringAfter(",").length * 3) / 4)
                                    val sizeKb = (approxBytes / 1024).coerceAtLeast(1)
                                    currentOnPicked.value(
                                        PickedPhoto(
                                            dataUrl = compressedUrl,
                                            fileName = fileName,
                                            sizeKb = sizeKb
                                        )
                                    )
                                },
                                onFallback = {
                                    val approxBytes = ((rawDataUrl.substringAfter(",").length * 3) / 4)
                                    val sizeKb = (approxBytes / 1024).coerceAtLeast(1)
                                    currentOnPicked.value(
                                        PickedPhoto(
                                            dataUrl = rawDataUrl,
                                            fileName = fileName,
                                            sizeKb = sizeKb
                                        )
                                    )
                                }
                            )
                        }
                    }
                    reader.onerror = {
                        currentOnError.value("Failed to read photo from device.")
                    }
                    reader.readAsDataURL(file)
                }
                input.remove()
            }

            input.click()
        } catch (e: Throwable) {
            currentOnError.value("Unable to open photo picker.")
        }
    }
}

private fun compressImageDataUrl(
    rawDataUrl: String,
    maxDimension: Int,
    quality: Double,
    onComplete: (String) -> Unit,
    onFallback: () -> Unit
) {
    try {
        val img = HtmlImage()
        img.onload = {
            try {
                var targetW = img.naturalWidth.takeIf { it > 0 } ?: img.width
                var targetH = img.naturalHeight.takeIf { it > 0 } ?: img.height
                if (targetW <= 0 || targetH <= 0) {
                    onFallback()
                } else {
                    if (targetW > maxDimension || targetH > maxDimension) {
                        val scale = maxDimension.toDouble() / maxOf(targetW, targetH).toDouble()
                        targetW = (targetW * scale).toInt().coerceAtLeast(1)
                        targetH = (targetH * scale).toInt().coerceAtLeast(1)
                    }
                    val canvas = document.createElement("canvas") as HTMLCanvasElement
                    canvas.width = targetW
                    canvas.height = targetH
                    val ctx = canvas.getContext("2d") as? CanvasRenderingContext2D
                    if (ctx != null) {
                        ctx.drawImage(img, 0.0, 0.0, targetW.toDouble(), targetH.toDouble())
                        val compressed = canvas.toDataURL("image/jpeg", quality)
                        onComplete(compressed)
                    } else {
                        onFallback()
                    }
                }
            } catch (_: Throwable) {
                onFallback()
            }
        }
        img.onerror = { _, _, _, _, _ -> onFallback() }
        img.src = rawDataUrl
    } catch (_: Throwable) {
        onFallback()
    }
}

actual fun decodeDataUrlToImageBitmap(dataUrl: String): ImageBitmap? {
    return try {
        val bytes = decodeBase64DataUrl(dataUrl) ?: return null
        SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
    } catch (_: Throwable) {
        null
    }
}
