package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Dynamic theme-aware tokens backed by LocalMojoliPalette so switching themes
// updates every screen, surface, dock, gradient, card, chip, and border coherently.
val SilkPorcelain: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.background

val IvoryCard: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.card

val SoftBlushSurface: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.softSurface

val ChampagneTint: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.champagneTint

val RoseSandBorder: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.border

val VelvetMulberry: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.primary

val DeepMulberry: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.deepPrimary

val RosePetalContainer: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.primaryContainer

val OnRosePetal: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.onPrimaryContainer

val TerracottaBlush: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.secondary

val TerracottaContainer: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.secondaryContainer

val OnTerracottaContainer: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.onSecondaryContainer

val ChampagneGold: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.tertiary

val ChampagneGoldContainer: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.tertiaryContainer

val OnChampagneGold: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.onTertiaryContainer

val EspressoPlumInk: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.ink

val MauveTaupeText: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.mutedText

val SoftMauveHint: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.hintText

val VelvetDockBg: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.dockBg

val VelvetDockMid: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.dockMid

val VelvetDockLight: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.dockLight

val VelvetCanopyCard: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.canopyCard

val PearlOnDock: Color
    @Composable @ReadOnlyComposable get() = LocalMojoliPalette.current.pearlOnDock

// Semantic Status Colors (consistent and high-contrast across all salon themes)
val SageGreen = Color(0xFF2A6F52)
val SageContainer = Color(0xFFE5F4EC)
val AmberHoney = Color(0xFF9E641E)
val AmberContainer = Color(0xFFFDF3E2)
val CoralAlert = Color(0xFFB53F33)
val CoralAlertContainer = Color(0xFFFCEAE8)
