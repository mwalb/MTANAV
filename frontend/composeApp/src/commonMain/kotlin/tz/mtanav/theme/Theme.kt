package tz.mtanav.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Primary = Color(0xFF114B3F)
val PrimaryDark = Color(0xFF0A332B)
val PrimaryLight = Color(0xFFE4F3F0)
val Action = Color(0xFF2D8A68)
val Accent = Color(0xFFF5A623)
val Background = Color(0xFFF7F8F5)
val Surface = Color(0xFFFFFFFF)
val TextPrimary = Color(0xFF24332F)
val TextSecondary = Color(0xFF687773)
val Border = Color(0xFFE1E8E4)
val Success = Color(0xFF247A50)
val Warning = Color(0xFF946313)
val Error = Color(0xFFB83C42)

val AuthPrimaryGreen = Color(0xFF0F4C3A)
val AuthPrimaryGreenDisabled = Color(0xFF0F4C3A).copy(alpha = 0.72f)
val PrimaryDeepBlue = Primary
val PrimaryBlue = Color(0xFF1A6052)
val CampnavDeepBlue = Primary
val CampnavBlue = Color(0xFF1A6052)
val AppBackground = Background
val SurfaceWhite = Surface
val ActionTeal = Action
val HighlightGold = Accent
val SuccessGreen = Success
val ErrorRed = Error

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = Surface,
    primaryContainer = PrimaryLight,
    onPrimaryContainer = PrimaryDark,
    secondary = Action,
    onSecondary = Surface,
    tertiary = Accent,
    onTertiary = TextPrimary,
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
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
    background = Color(0xFF121B19),
    onBackground = Color(0xFFE4F3F0),
    surface = Color(0xFF1A2624),
    onSurface = Color(0xFFE4F3F0),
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

