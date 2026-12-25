package tz.mtanav.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.MtanavLocale
import tz.mtanav.model.MtanavStrings
import tz.mtanav.theme.*

data class PickedPhoto(
    val dataUrl: String,
    val fileName: String,
    val sizeKb: Int
)

@Composable
expect fun rememberPhotoPicker(
    onPhotoPicked: (PickedPhoto) -> Unit,
    onError: (String) -> Unit = {}
): () -> Unit

expect fun decodeDataUrlToImageBitmap(dataUrl: String): ImageBitmap?

internal fun decodeBase64DataUrl(dataUrl: String): ByteArray? {
    val commaIdx = dataUrl.indexOf(',')
    if (commaIdx < 0) return null
    val base64 = dataUrl.substring(commaIdx + 1).filter { !it.isWhitespace() }
    if (base64.isEmpty()) return null

    val table = IntArray(128) { -1 }
    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    for (i in alphabet.indices) {
        table[alphabet[i].code] = i
    }

    val out = ByteArray((base64.length * 3) / 4)
    var outIdx = 0
    var buffer = 0
    var bits = 0

    for (ch in base64) {
        if (ch == '=') break
        val code = ch.code
        if (code >= 128) continue
        val value = table[code]
        if (value < 0) continue
        buffer = (buffer shl 6) or value
        bits += 6
        if (bits >= 8) {
            bits -= 8
            if (outIdx < out.size) {
                out[outIdx++] = ((buffer shr bits) and 0xFF).toByte()
            }
        }
    }
    return out.copyOf(outIdx)
}

@Composable
fun PhotoUploadField(
    photoUrl: String?,
    onPhotoPicked: (PickedPhoto) -> Unit,
    onRemovePhoto: (() -> Unit)? = null,
    label: String? = null,
    helperText: String? = null,
    sizeKb: Int? = null,
    language: AppLanguage = MtanavLocale.current,
    modifier: Modifier = Modifier
) {
    var pickerError by remember { mutableStateOf<String?>(null) }
    val launchPicker = rememberPhotoPicker(
        onPhotoPicked = { picked ->
            pickerError = null
            onPhotoPicked(picked)
        },
        onError = { err ->
            pickerError = err
        }
    )

    val previewBitmap = remember(photoUrl) {
        if (!photoUrl.isNullOrBlank() && photoUrl.startsWith("data:image")) {
            decodeDataUrlToImageBitmap(photoUrl)
        } else {
            null
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        if (!photoUrl.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PrimaryLight)
                            .clickable { launchPicker() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = label ?: "Uploaded photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AppImage(
                                imageUrl = photoUrl,
                                fallbackIcon = "📷",
                                categoryType = "PRODUCT",
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (language == AppLanguage.SW) "Picha Imechaguliwa" else "Photo Ready",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                        val infoLine = if (sizeKb != null && sizeKb > 0) {
                            if (language == AppLanguage.SW) "Imepunguzwa ukubwa • ${sizeKb} KB" else "Auto-compressed • ${sizeKb} KB"
                        } else {
                            if (language == AppLanguage.SW) "Tayari kuonekana dukani" else "Ready for your shop"
                        }
                        Text(
                            text = infoLine,
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = launchPicker,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, AuthPrimaryGreen),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(
                                    imageVector = MtanavIcons.PhotoCamera,
                                    contentDescription = null,
                                    tint = AuthPrimaryGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = MtanavStrings.changePhoto(language),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AuthPrimaryGreen
                                )
                            }
                            if (onRemovePhoto != null) {
                                TextButton(
                                    onClick = onRemovePhoto,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(
                                        text = MtanavStrings.removePhoto(language),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ErrorRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PrimaryLight.copy(alpha = 0.45f),
                border = BorderStroke(1.5.dp, AuthPrimaryGreen.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { launchPicker() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AuthPrimaryGreen,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = MtanavIcons.PhotoCamera,
                                contentDescription = null,
                                tint = HighlightGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Text(
                        text = MtanavStrings.uploadPhotoTakePicture(language),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AuthPrimaryGreen
                    )
                    Text(
                        text = helperText ?: if (language == AppLanguage.SW) {
                            "Chagua kutoka simu au piga picha • Hupunguza MB moja kwa moja"
                        } else {
                            "Pick from phone gallery or camera • Auto-compressed for mobile data"
                        },
                        fontSize = 11.5.sp,
                        color = TextSecondary
                    )
                }
            }
        }

        pickerError?.let { err ->
            Text(
                text = err,
                fontSize = 11.5.sp,
                color = ErrorRed,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
