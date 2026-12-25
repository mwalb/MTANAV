package tz.mtanav.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

@Composable
actual fun rememberPhotoPicker(
    onPhotoPicked: (PickedPhoto) -> Unit,
    onError: (String) -> Unit
): () -> Unit = {
    onError("Photo picker is not available on this target.")
}

actual fun decodeDataUrlToImageBitmap(dataUrl: String): ImageBitmap? = null
