package com.shadow.storyvault.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.shadow.storyvault.data.prefs.ThemeMode

private val LightColors = lightColorScheme(
    primary = LightInk.indigo,
    onPrimary = Color.White,
    primaryContainer = LightInk.indigoContainer,
    onPrimaryContainer = LightInk.onIndigoContainer,
    inversePrimary = Color(0xFFAFB9FF),
    secondary = LightInk.verdigris,
    onSecondary = Color.White,
    secondaryContainer = LightInk.verdigrisContainer,
    onSecondaryContainer = LightInk.onVerdigrisContainer,
    tertiary = LightInk.madder,
    onTertiary = Color.White,
    tertiaryContainer = LightInk.madderContainer,
    onTertiaryContainer = LightInk.onMadderContainer,
    background = LightInk.background,
    onBackground = LightInk.text,
    surface = LightInk.surface,
    onSurface = LightInk.text,
    surfaceVariant = LightInk.high,
    onSurfaceVariant = LightInk.soft,
    surfaceTint = LightInk.surface,
    surfaceBright = LightInk.lowest,
    surfaceDim = LightInk.highest,
    surfaceContainerLowest = LightInk.lowest,
    surfaceContainerLow = LightInk.low,
    surfaceContainer = LightInk.container,
    surfaceContainerHigh = LightInk.high,
    surfaceContainerHighest = LightInk.highest,
    outline = LightInk.outline,
    outlineVariant = LightInk.hairline,
    inverseSurface = LightInk.text,
    inverseOnSurface = LightInk.background,
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = LightInk.madderContainer,
    onErrorContainer = LightInk.onMadderContainer
)

private val DarkColors = darkColorScheme(
    primary = DarkInk.indigo,
    onPrimary = DarkInk.onIndigo,
    primaryContainer = DarkInk.indigoContainer,
    onPrimaryContainer = DarkInk.onIndigoContainer,
    inversePrimary = Color(0xFF35408F),
    secondary = DarkInk.verdigris,
    onSecondary = DarkInk.onVerdigris,
    secondaryContainer = DarkInk.verdigrisContainer,
    onSecondaryContainer = DarkInk.onVerdigrisContainer,
    tertiary = DarkInk.madder,
    onTertiary = DarkInk.onMadder,
    tertiaryContainer = DarkInk.madderContainer,
    onTertiaryContainer = DarkInk.onMadderContainer,
    background = DarkInk.background,
    onBackground = DarkInk.text,
    surface = DarkInk.surface,
    onSurface = DarkInk.text,
    surfaceVariant = DarkInk.high,
    onSurfaceVariant = DarkInk.soft,
    surfaceTint = DarkInk.surface,
    surfaceBright = DarkInk.highest,
    surfaceDim = DarkInk.lowest,
    surfaceContainerLowest = DarkInk.lowest,
    surfaceContainerLow = DarkInk.low,
    surfaceContainer = DarkInk.container,
    surfaceContainerHigh = DarkInk.high,
    surfaceContainerHighest = DarkInk.highest,
    outline = DarkInk.outline,
    outlineVariant = DarkInk.hairline,
    inverseSurface = DarkInk.text,
    inverseOnSurface = DarkInk.background,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF561A17),
    errorContainer = DarkInk.madderContainer,
    onErrorContainer = DarkInk.onMadderContainer
)

private val VaultShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(AppDimens.radiusSm),
    medium = RoundedCornerShape(AppDimens.radiusMd),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(AppDimens.radiusLg)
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
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography,
            shapes = VaultShapes,
            content = content
        )
    }
}
