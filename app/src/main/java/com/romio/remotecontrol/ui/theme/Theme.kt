// language: Kotlin, file: ui/theme/Theme.kt, target: Jetpack Compose Material 3
package com.romio.remotecontrol.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Violet = Color(0xFF8B7CFF)
val Cyan = Color(0xFF35C9F0)
val Ink = Color(0xFF06070C)
val Rose = Color(0xFFFF6B9D)

private val DarkScheme = darkColorScheme(
    primary = Violet,
    onPrimary = Color(0xFF090713),
    primaryContainer = Color(0xFF2A2350),
    onPrimaryContainer = Color(0xFFEDE9FF),
    secondary = Cyan,
    onSecondary = Color(0xFF03161D),
    secondaryContainer = Color(0xFF123039),
    onSecondaryContainer = Color(0xFFD5F6FF),
    tertiary = Rose,
    background = Ink,
    onBackground = Color(0xFFF2F3F7),
    surface = Color(0xFF0C0E17),
    onSurface = Color(0xFFE6E8F0),
    surfaceVariant = Color(0xFF141827),
    onSurfaceVariant = Color(0xFF9AA1B8),
    outline = Color(0xFF2A3045),
    outlineVariant = Color(0xFF1B2030),
    error = Color(0xFFFF6B81),
    onError = Color(0xFF1A0308)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF5B48D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E2FF),
    onPrimaryContainer = Color(0xFF1B1447),
    secondary = Color(0xFF007C9E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDEFF9),
    onSecondaryContainer = Color(0xFF00313F),
    tertiary = Color(0xFFB3336A),
    background = Color(0xFFEEF1F8),
    onBackground = Color(0xFF0D1020),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF12162A),
    surfaceVariant = Color(0xFFE4E8F2),
    onSurfaceVariant = Color(0xFF4A5170),
    outline = Color(0xFFC5CCDC),
    outlineVariant = Color(0xFFDDE2EC),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val RomioTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun RomioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = RomioTypography,
        content = content
    )
}
