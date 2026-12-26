package tz.mtanav.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Primary = Color(0xFF0F4C3A)
val PrimaryDark = Color(0xFF093528)
val PrimaryLight = Color(0xFFE4F3EE)
val Action = Color(0xFF1F7A5D)
val Accent = Color(0xFFD4AF37)
val AccentAmber = Color(0xFFF59E0B)
val Background = Color(0xFFF7F8F5)
val Surface = Color(0xFFFFFFFF)
val TextPrimary = Color(0xFF1E2D28)
val TextSecondary = Color(0xFF61726C)
val Border = Color(0xFFDDE6E2)
val AuthInputBorder = Color(0xFFCBD5E1)
val AuthCardSurface = Color(0xFFF8FAFC)
val WhatsAppActionGreen = Color(0xFF1FAF52)
val Success = Color(0xFF1E7B4F)
val Warning = Color(0xFFB45309)
val Error = Color(0xFFB83C42)

val AuthPrimaryGreen = Color(0xFF0F4C3A)
val AuthPrimaryGreenDisabled = Color(0xFF0F4C3A).copy(alpha = 0.72f)
val PrimaryDeepBlue = Primary
val PrimaryBlue = Color(0xFF16614B)
val CampnavDeepBlue = Primary
val CampnavBlue = Color(0xFF16614B)
val AppBackground = Background
val SurfaceWhite = Surface
val ActionTeal = Action
val HighlightGold = AccentAmber
val BrandGold = Accent
val SuccessGreen = Success
val ErrorRed = Error

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = Surface,
    primaryContainer = PrimaryLight,
    onPrimaryContainer = PrimaryDark,
    secondary = Action,
    onSecondary = Surface,
    tertiary = AccentAmber,
    onTertiary = TextPrimary,
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceTint = Color.Transparent,
    error = Error,
    onError = Surface
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryLight,
    onPrimary = PrimaryDark,
    primaryContainer = PrimaryDark,
    onPrimaryContainer = PrimaryLight,
    secondary = Action,
    onSecondary = Surface,
    tertiary = Accent,
    onTertiary = TextPrimary,
    background = Color(0xFF0D1814),
    onBackground = Color(0xFFE4F3EE),
    surface = Color(0xFF152520),
    onSurface = Color(0xFFE4F3EE),
    error = Error,
    onError = Surface
)

@Composable
fun MtanavTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
