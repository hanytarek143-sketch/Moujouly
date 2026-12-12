package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val RozetLightColorScheme = lightColorScheme(
    primary = VelvetMulberry,
    onPrimary = Color.White,
    primaryContainer = RosePetalContainer,
    onPrimaryContainer = OnRosePetal,
    secondary = TerracottaBlush,
    onSecondary = Color.White,
    secondaryContainer = SoftBlushSurface,
    onSecondaryContainer = EspressoPlumInk,
    tertiary = ChampagneGold,
    onTertiary = Color.White,
    tertiaryContainer = ChampagneGoldContainer,
    onTertiaryContainer = OnChampagneGold,
    background = SilkPorcelain,
    onBackground = EspressoPlumInk,
    surface = IvoryCard,
    onSurface = EspressoPlumInk,
    surfaceVariant = SoftBlushSurface,
    onSurfaceVariant = MauveTaupeText,
    outline = RoseSandBorder,
    outlineVariant = RoseSandBorder,
    error = CoralAlert,
    onError = Color.White,
    errorContainer = CoralAlertContainer,
    onErrorContainer = OnTerracottaContainer
)

private val RozetShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RozetTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = RozetLightColorScheme,
            typography = Typography,
            shapes = RozetShapes,
            content = content
        )
    }
}
