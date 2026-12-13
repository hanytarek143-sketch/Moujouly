package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private fun mojoliLightColorScheme(palette: MojoliPalette) = lightColorScheme(
    primary = palette.primary,
    onPrimary = Color.White,
    primaryContainer = palette.primaryContainer,
    onPrimaryContainer = palette.onPrimaryContainer,
    secondary = palette.secondary,
    onSecondary = Color.White,
    secondaryContainer = palette.softSurface,
    onSecondaryContainer = palette.ink,
    tertiary = palette.tertiary,
    onTertiary = Color.White,
    tertiaryContainer = palette.tertiaryContainer,
    onTertiaryContainer = palette.onTertiaryContainer,
    background = palette.background,
    onBackground = palette.ink,
    surface = palette.card,
    onSurface = palette.ink,
    surfaceVariant = palette.softSurface,
    onSurfaceVariant = palette.mutedText,
    outline = palette.border,
    outlineVariant = palette.border,
    error = CoralAlert,
    onError = Color.White,
    errorContainer = CoralAlertContainer,
    onErrorContainer = palette.onSecondaryContainer
)

private val RozetShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RozetTheme(
    themePreset: MojoliThemePreset = MojoliThemePreset.ROSE_CREAM,
    content: @Composable () -> Unit
) {
    val palette = themePreset.palette
    val colorScheme = remember(themePreset) { mojoliLightColorScheme(palette) }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalMojoliPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = RozetShapes,
            content = content
        )
    }
}
