@file:JvmName("PhotoPickerAndroid")

package tz.mtanav.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.MtanavLocale
import tz.mtanav.theme.AuthPrimaryGreen
import tz.mtanav.theme.SurfaceWhite
import java.io.ByteArrayOutputStream

private fun compressBitmapToPickedPhoto(bitmap: Bitmap, fileName: String): PickedPhoto {
    val maxDim = 900
    val scaledBitmap = if (bitmap.width > maxDim || bitmap.height > maxDim) {
        val scale = maxDim.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat()
        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(bitmap, w, h, true)
    } else {
        bitmap
    }
    val output = ByteArrayOutputStream()
    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 72, output)
    val jpegBytes = output.toByteArray()
    val encoded = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
    val dataUrl = "data:image/jpeg;base64,$encoded"
    val sizeKb = (jpegBytes.size / 1024).coerceAtLeast(1)
    return PickedPhoto(dataUrl = dataUrl, fileName = fileName, sizeKb = sizeKb)
}

@Composable
actual fun rememberPhotoPicker(
    onPhotoPicked: (PickedPhoto) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val language = MtanavLocale.current
    val currentOnPicked = rememberUpdatedState(onPhotoPicked)
    val currentOnError = rememberUpdatedState(onError)
    var showSourceDialog by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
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
            currentOnPicked.value(compressBitmapToPickedPhoto(rawBitmap, uri.lastPathSegment ?: "photo.jpg"))
        } catch (_: Throwable) {
            currentOnError.value("Failed to load selected photo.")
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap == null) return@rememberLauncherForActivityResult
        try {
            currentOnPicked.value(compressBitmapToPickedPhoto(bitmap, "camera_${System.currentTimeMillis()}.jpg"))
        } catch (_: Throwable) {
            currentOnError.value("Failed to process camera photo.")
        }
    }

    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            title = {
                Text(
                    text = if (language == AppLanguage.SW) "Chagua Picha" else "Choose Photo Source",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            showSourceDialog = false
                            try {
                                cameraLauncher.launch(null)
                            } catch (_: Throwable) {
                                currentOnError.value("Unable to open camera.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen, contentColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (language == AppLanguage.SW) "Piga Picha (Kamera)" else "Take Picture (Camera)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            showSourceDialog = false
                            try {
                                galleryLauncher.launch("image/*")
                            } catch (_: Throwable) {
                                currentOnError.value("Unable to open gallery.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (language == AppLanguage.SW) "Chagua Kutoka Galari" else "Choose from Gallery", fontWeight = FontWeight.Bold, color = AuthPrimaryGreen)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSourceDialog = false }) {
                    Text(if (language == AppLanguage.SW) "Ghairi" else "Cancel")
                }
            }
        )
    }

    return { showSourceDialog = true }
}

actual fun decodeDataUrlToImageBitmap(dataUrl: String): ImageBitmap? {
    return try {
        val bytes = decodeBase64DataUrl(dataUrl) ?: return null
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}
