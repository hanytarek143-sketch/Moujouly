package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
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
private fun rememberAnimatedPalette(
    target: MojoliPalette,
    reduceMotion: Boolean
): MojoliPalette {
    if (reduceMotion) return target
    val spec = remember { tween<Color>(durationMillis = 320, easing = FastOutSlowInEasing) }

    val background by animateColorAsState(target.background, spec, label = "theme_bg")
    val card by animateColorAsState(target.card, spec, label = "theme_card")
    val softSurface by animateColorAsState(target.softSurface, spec, label = "theme_soft")
    val champagneTint by animateColorAsState(target.champagneTint, spec, label = "theme_champagne")
    val border by animateColorAsState(target.border, spec, label = "theme_border")
    val primary by animateColorAsState(target.primary, spec, label = "theme_primary")
    val deepPrimary by animateColorAsState(target.deepPrimary, spec, label = "theme_deep_primary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "theme_primary_c")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "theme_on_primary_c")
    val secondary by animateColorAsState(target.secondary, spec, label = "theme_secondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "theme_secondary_c")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "theme_on_secondary_c")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "theme_tertiary")
    val tertiaryContainer by animateColorAsState(target.tertiaryContainer, spec, label = "theme_tertiary_c")
    val onTertiaryContainer by animateColorAsState(target.onTertiaryContainer, spec, label = "theme_on_tertiary_c")
    val ink by animateColorAsState(target.ink, spec, label = "theme_ink")
    val mutedText by animateColorAsState(target.mutedText, spec, label = "theme_muted")
    val hintText by animateColorAsState(target.hintText, spec, label = "theme_hint")
    val dockBg by animateColorAsState(target.dockBg, spec, label = "theme_dock_bg")
    val dockMid by animateColorAsState(target.dockMid, spec, label = "theme_dock_mid")
    val dockLight by animateColorAsState(target.dockLight, spec, label = "theme_dock_light")
    val canopyCard by animateColorAsState(target.canopyCard, spec, label = "theme_canopy")
    val pearlOnDock by animateColorAsState(target.pearlOnDock, spec, label = "theme_pearl")

    return MojoliPalette(
        background = background,
        card = card,
        softSurface = softSurface,
        champagneTint = champagneTint,
        border = border,
        primary = primary,
        deepPrimary = deepPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        ink = ink,
        mutedText = mutedText,
        hintText = hintText,
        dockBg = dockBg,
        dockMid = dockMid,
        dockLight = dockLight,
        canopyCard = canopyCard,
        pearlOnDock = pearlOnDock,
        swatches = target.swatches
    )
}

@Composable
fun RozetTheme(
    themePreset: MojoliThemePreset = MojoliThemePreset.ROSE_CREAM,
    content: @Composable () -> Unit
) {
    val reduceMotion = rememberReducedMotionEnabled()
    val palette = rememberAnimatedPalette(target = themePreset.palette, reduceMotion = reduceMotion)
    val colorScheme = remember(palette) { mojoliLightColorScheme(palette) }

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
