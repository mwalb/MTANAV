package tz.mtanav.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import tz.mtanav.config.ApiConfig
import tz.mtanav.theme.PrimaryLight
import tz.mtanav.theme.TextPrimary

expect suspend fun loadNetworkImageBitmap(url: String): ImageBitmap?

private const val MAX_IMAGE_CACHE_SIZE = 120
private val imageBitmapCache = mutableMapOf<String, ImageBitmap>()

private fun putCachedBitmap(key: String, bitmap: ImageBitmap) {
    if (imageBitmapCache.size >= MAX_IMAGE_CACHE_SIZE && !imageBitmapCache.containsKey(key)) {
        val oldestKey = imageBitmapCache.keys.firstOrNull()
        if (oldestKey != null) {
            imageBitmapCache.remove(oldestKey)
        }
    }
    imageBitmapCache[key] = bitmap
}

private fun resolveImageUrl(rawUrl: String?): String? {
    val trimmed = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return when {
        trimmed.startsWith("data:image") -> trimmed
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
        trimmed.startsWith("/") -> ApiConfig.getBaseUrl().substringBefore("/api") + trimmed
        else -> trimmed
    }
}

@Composable
fun AppThumbnail(
    imageUrl: String?,
    fallbackIcon: String = "📦",
    categoryType: String = "PRODUCT",
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    contentDescription: String? = null
) {
    val (bgColor, textColor) = when (categoryType.uppercase()) {
        "PRODUCT" -> Pair(Color(0xFFE0F2FE), Color(0xFF0369A1))
        "SERVICE" -> Pair(Color(0xFFF3E8FF), Color(0xFF6B21A8))
        "BUSINESS" -> Pair(Color(0xFFFEF3C7), Color(0xFF92400E))
        else -> Pair(PrimaryLight, TextPrimary)
    }

    val resolvedUrl = remember(imageUrl) { resolveImageUrl(imageUrl) }
    val syncBitmap = remember(resolvedUrl) {
        when {
            resolvedUrl == null -> null
            resolvedUrl.startsWith("data:image") -> decodeDataUrlToImageBitmap(resolvedUrl)
            else -> imageBitmapCache[resolvedUrl]
        }
    }

    var networkBitmap by remember(resolvedUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(resolvedUrl) {
        if (resolvedUrl != null && !resolvedUrl.startsWith("data:image") &&
            (resolvedUrl.startsWith("http://") || resolvedUrl.startsWith("https://"))
        ) {
            val cached = imageBitmapCache[resolvedUrl]
            if (cached != null) {
                networkBitmap = cached
            } else {
                val loaded = loadNetworkImageBitmap(resolvedUrl)
                if (loaded != null) {
                    putCachedBitmap(resolvedUrl, loaded)
                    networkBitmap = loaded
                }
            }
        } else {
            networkBitmap = null
        }
    }

    val displayBitmap = syncBitmap ?: networkBitmap

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (displayBitmap != null) {
            Image(
                bitmap = displayBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val vectorIcon = MtanavIcons.getVectorForCategoryOrEmoji(fallbackIcon, categoryType)
            Icon(
                imageVector = vectorIcon,
                contentDescription = contentDescription,
                tint = textColor,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun AppImage(
    imageUrl: String?,
    fallbackIcon: String = "🏪",
    categoryType: String = "BUSINESS",
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    AppThumbnail(
        imageUrl = imageUrl,
        fallbackIcon = fallbackIcon,
        categoryType = categoryType,
        modifier = modifier,
        shape = shape,
        contentDescription = contentDescription
    )
}
