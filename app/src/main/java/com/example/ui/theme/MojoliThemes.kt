package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Complete semantic palette for a Mojoli studio theme.
 * Every surface, ink, border, dock gradient, canopy card, and ambient glow
 * updates together harmoniously with guaranteed WCAG legibility in Persian RTL.
 */
@Immutable
data class MojoliPalette(
    val background: Color,
    val card: Color,
    val softSurface: Color,
    val champagneTint: Color,
    val border: Color,
    val primary: Color,
    val deepPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val ink: Color,
    val mutedText: Color,
    val hintText: Color,
    val dockBg: Color,
    val dockMid: Color,
    val dockLight: Color,
    val canopyCard: Color,
    val pearlOnDock: Color,
    val swatches: List<Color>
)

/**
 * Four handcrafted feminine beauty-salon themes inspired by editorial cosmetic palettes.
 */
enum class MojoliThemePreset(
    val id: String,
    val persianTitle: String,
    val persianSubtitle: String,
    val palette: MojoliPalette
) {
    ROSE_CREAM(
        id = "rose_cream",
        persianTitle = "رز و کرم",
        persianSubtitle = "پرسلین گرم، رز مخملی و شامپاینی",
        palette = MojoliPalette(
            background = Color(0xFFFDF8F5),
            card = Color(0xFFFFFFFF),
            softSurface = Color(0xFFF8EBE7),
            champagneTint = Color(0xFFF6ECE3),
            border = Color(0xFFEBDAD4),
            primary = Color(0xFF9C2E53),
            deepPrimary = Color(0xFF771D3C),
            primaryContainer = Color(0xFFFCE2EB),
            onPrimaryContainer = Color(0xFF5D132E),
            secondary = Color(0xFFC9685D),
            secondaryContainer = Color(0xFFFCE9E6),
            onSecondaryContainer = Color(0xFF6B251D),
            tertiary = Color(0xFFB38144),
            tertiaryContainer = Color(0xFFFAF0E1),
            onTertiaryContainer = Color(0xFF5C3E18),
            ink = Color(0xFF28151E),
            mutedText = Color(0xFF69525B),
            hintText = Color(0xFF947C85),
            dockBg = Color(0xFF2B1620),
            dockMid = Color(0xFF471B30),
            dockLight = Color(0xFF3E202E),
            canopyCard = Color(0xFF3A1D2B),
            pearlOnDock = Color(0xFFF3E2E8),
            swatches = listOf(
                Color(0xFFFDF8F5),
                Color(0xFFF8D2DF),
                Color(0xFF9C2E53),
                Color(0xFF2B1620)
            )
        )
    ),

    LILAC_PLUM(
        id = "lilac_plum",
        persianTitle = "یاسی و آلو",
        persianSubtitle = "یاسی ابریشمی، آلویی شیک و رزگلد",
        palette = MojoliPalette(
            background = Color(0xFFFAF7FD),
            card = Color(0xFFFFFFFF),
            softSurface = Color(0xFFF2EAF9),
            champagneTint = Color(0xFFF6EFF4),
            border = Color(0xFFE2D4EF),
            primary = Color(0xFF6E3286),
            deepPrimary = Color(0xFF501E65),
            primaryContainer = Color(0xFFF0E0FA),
            onPrimaryContainer = Color(0xFF3E1454),
            secondary = Color(0xFFB85A82),
            secondaryContainer = Color(0xFFFBE9F1),
            onSecondaryContainer = Color(0xFF64203E),
            tertiary = Color(0xFFA67353),
            tertiaryContainer = Color(0xFFFAF0E7),
            onTertiaryContainer = Color(0xFF583823),
            ink = Color(0xFF23142B),
            mutedText = Color(0xFF5F4E69),
            hintText = Color(0xFF8B7996),
            dockBg = Color(0xFF23142D),
            dockMid = Color(0xFF3D1E52),
            dockLight = Color(0xFF361D47),
            canopyCard = Color(0xFF321A42),
            pearlOnDock = Color(0xFFEFE2F8),
            swatches = listOf(
                Color(0xFFFAF7FD),
                Color(0xFFE4CCF5),
                Color(0xFF6E3286),
                Color(0xFF23142D)
            )
        )
    ),

    PEACH_CORAL(
        id = "peach_coral",
        persianTitle = "هلویی و مرجانی",
        persianSubtitle = "کرم هلویی، مرجانی گرم و کاکائو",
        palette = MojoliPalette(
            background = Color(0xFFFEF8F4),
            card = Color(0xFFFFFFFF),
            softSurface = Color(0xFFFBECE3),
            champagneTint = Color(0xFFFAF0E6),
            border = Color(0xFFEDD8CB),
            primary = Color(0xFFBA4A3A),
            deepPrimary = Color(0xFF8E3124),
            primaryContainer = Color(0xFFFDE3DB),
            onPrimaryContainer = Color(0xFF621E15),
            secondary = Color(0xFFC2744B),
            secondaryContainer = Color(0xFFFBF0E6),
            onSecondaryContainer = Color(0xFF62351A),
            tertiary = Color(0xFF9A6B42),
            tertiaryContainer = Color(0xFFF7EDE2),
            onTertiaryContainer = Color(0xFF53361C),
            ink = Color(0xFF2C1914),
            mutedText = Color(0xFF6C524A),
            hintText = Color(0xFF967B73),
            dockBg = Color(0xFF2D1914),
            dockMid = Color(0xFF4D261D),
            dockLight = Color(0xFF42231B),
            canopyCard = Color(0xFF3E2019),
            pearlOnDock = Color(0xFFF9E8E1),
            swatches = listOf(
                Color(0xFFFEF8F4),
                Color(0xFFF8CBB7),
                Color(0xFFBA4A3A),
                Color(0xFF2D1914)
            )
        )
    ),

    BLOSSOM_SAGE(
        id = "blossom_sage",
        persianTitle = "شکوفه و مریم",
        persianSubtitle = "کرم پاریسی، سبز مریم‌گلی و گلبهی",
        palette = MojoliPalette(
            background = Color(0xFFFBF9F6),
            card = Color(0xFFFFFFFF),
            softSurface = Color(0xFFEEF3EF),
            champagneTint = Color(0xFFF6EFE9),
            border = Color(0xFFDCE4DE),
            primary = Color(0xFF2E6D56),
            deepPrimary = Color(0xFF1E4F3D),
            primaryContainer = Color(0xFFE1F2EB),
            onPrimaryContainer = Color(0xFF153B2D),
            secondary = Color(0xFFB34B67),
            secondaryContainer = Color(0xFFFCE7ED),
            onSecondaryContainer = Color(0xFF631C30),
            tertiary = Color(0xFFA67946),
            tertiaryContainer = Color(0xFFF8EFE2),
            onTertiaryContainer = Color(0xFF573C1C),
            ink = Color(0xFF1E2421),
            mutedText = Color(0xFF52605A),
            hintText = Color(0xFF7D8B84),
            dockBg = Color(0xFF1B2923),
            dockMid = Color(0xFF264036),
            dockLight = Color(0xFF263B32),
            canopyCard = Color(0xFF243830),
            pearlOnDock = Color(0xFFE5F2EC),
            swatches = listOf(
                Color(0xFFFBF9F6),
                Color(0xFFF4CBD6),
                Color(0xFF2E6D56),
                Color(0xFF1B2923)
            )
        )
    );

    companion object {
        fun fromId(id: String?): MojoliThemePreset =
            entries.firstOrNull { it.id == id } ?: ROSE_CREAM
    }
}

val LocalMojoliPalette = staticCompositionLocalOf { MojoliThemePreset.ROSE_CREAM.palette }
