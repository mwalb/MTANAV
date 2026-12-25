@file:JvmName("PhotoPickerAndroid")

package tz.mtanav.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream

@Composable
actual fun rememberPhotoPicker(
    onPhotoPicked: (PickedPhoto) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val currentOnPicked = rememberUpdatedState(onPhotoPicked)
    val currentOnError = rememberUpdatedState(onError)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }

            val maxDim = 900
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim * 2 || boundsOpts.outHeight / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            if (rawBitmap == null) {
                currentOnError.value("Could not decode selected photo.")
                return@rememberLauncherForActivityResult
            }

            val scaledBitmap = if (rawBitmap.width > maxDim || rawBitmap.height > maxDim) {
                val scale = maxDim.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).toFloat()
                val w = (rawBitmap.width * scale).toInt().coerceAtLeast(1)
                val h = (rawBitmap.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rawBitmap, w, h, true)
            } else {
                rawBitmap
            }

            val output = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 72, output)
            val jpegBytes = output.toByteArray()
            val encoded = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
            val dataUrl = "data:image/jpeg;base64,$encoded"
            val sizeKb = (jpegBytes.size / 1024).coerceAtLeast(1)

            currentOnPicked.value(
                PickedPhoto(
                    dataUrl = dataUrl,
                    fileName = uri.lastPathSegment ?: "photo.jpg",
                    sizeKb = sizeKb
                )
            )
        } catch (e: Throwable) {
            currentOnError.value("Failed to load selected photo.")
        }
    }

    return {
        try {
            launcher.launch("image/*")
        } catch (_: Throwable) {
            currentOnError.value("Unable to open gallery.")
        }
    }
}

actual fun decodeDataUrlToImageBitmap(dataUrl: String): ImageBitmap? {
    return try {
        val bytes = decodeBase64DataUrl(dataUrl) ?: return null
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}
