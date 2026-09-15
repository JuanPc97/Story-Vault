package com.shadow.storyvault.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.shadow.storyvault.data.prefs.ThemeMode

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E3F0),
    onPrimaryContainer = Color(0xFF10233A),
    secondary = Color(0xFF6B6258),
    onSecondary = Color.White,
    secondaryContainer = Sand,
    onSecondaryContainer = Ink,
    tertiary = Color(0xFF7A4E3A),
    background = Paper,
    onBackground = Ink,
    surface = PaperElevated,
    onSurface = Ink,
    surfaceVariant = Sand,
    onSurfaceVariant = InkSoft,
    outline = Color(0xFFC4BBAE),
    outlineVariant = Color(0xFFE4DCD0),
    error = Color(0xFFB42318)
)

private val DarkColors = darkColorScheme(
    primary = AccentDark,
    onPrimary = Color(0xFF10233A),
    primaryContainer = Color(0xFF2A405C),
    onPrimaryContainer = Color(0xFFD7E3F0),
    secondary = Color(0xFFC9C1B6),
    onSecondary = Night,
    secondaryContainer = NightElevated,
    onSecondaryContainer = Color(0xFFE7E0D6),
    tertiary = Color(0xFFE0B8A6),
    background = Night,
    onBackground = Color(0xFFF4EFE8),
    surface = NightElevated,
    onSurface = Color(0xFFF4EFE8),
    surfaceVariant = NightLine,
    onSurfaceVariant = Color(0xFFC9C1B6),
    outline = Color(0xFF4A4641),
    outlineVariant = Color(0xFF2F2C28),
    error = Color(0xFFE07A7A)
)

val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun StoryVaultTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography,
            content = content
        )
    }
}
