package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AppThemePalette(
    val key: String,
    val labelTr: String,
    val subtitleTr: String,
    val previewPrimaryHex: Long,
    val previewAccentHex: Long,
    val previewSurfaceHex: Long,
) {
    COBALT_PARCHMENT(
        key = "cobalt_parchment",
        labelTr = "Klasik Kâğıt & Mürekkep",
        subtitleTr = "Doğal kitap kâğıdı, grafit ve mat kömür",
        previewPrimaryHex = 0xFF1F2937,
        previewAccentHex = 0xFF9C4A2D,
        previewSurfaceHex = 0xFFF6F4EF,
    ),
    ANTIQUE_PARCHMENT(
        key = "antique_parchment",
        labelTr = "Sıcak Kâğıt & Deri",
        subtitleTr = "Sepya kâğıt, kahve cilt ve bakır tonu",
        previewPrimaryHex = 0xFF5C3A21,
        previewAccentHex = 0xFF9E5A34,
        previewSurfaceHex = 0xFFF5EFE4,
    ),
    EMERALD_LIBRARY(
        key = "emerald_library",
        labelTr = "Orman Kütüphanesi",
        subtitleTr = "Keten beyazı, koyu kütüphane yeşili ve pirinç",
        previewPrimaryHex = 0xFF1E4638,
        previewAccentHex = 0xFF8F6A32,
        previewSurfaceHex = 0xFFF4F6F4,
    ),
    AMOLED_OBSIDIAN(
        key = "amoled_obsidian",
        labelTr = "Saf Siyah (OLED)",
        subtitleTr = "Gerçek siyah ekran ve sıcak fildişi yazı",
        previewPrimaryHex = 0xFF000000,
        previewAccentHex = 0xFFC4A46C,
        previewSurfaceHex = 0xFF141416,
    ),
    ROSE_EDITORIAL(
        key = "rose_editorial",
        labelTr = "Bordo Cilt",
        subtitleTr = "Yumuşak krem, mat bordo ve toprak tonu",
        previewPrimaryHex = 0xFF6E2C3B,
        previewAccentHex = 0xFF965B4B,
        previewSurfaceHex = 0xFFFAF6F5,
    );

    companion object {
        fun fromKey(raw: String?): AppThemePalette =
            entries.firstOrNull { it.key == raw } ?: COBALT_PARCHMENT
    }
}

private val DefaultLightColorScheme = lightColorScheme(
    primary = InkPrimary,
    onPrimary = InkOnPrimary,
    primaryContainer = InkPrimaryContainer,
    onPrimaryContainer = InkOnPrimaryContainer,
    secondary = TerracottaPrimary,
    onSecondary = TerracottaOnSecondary,
    secondaryContainer = TerracottaSecondaryContainer,
    onSecondaryContainer = TerracottaOnSecondaryContainer,
    tertiary = PineTertiary,
    onTertiary = PineOnTertiary,
    tertiaryContainer = PineTertiaryContainer,
    onTertiaryContainer = PineOnTertiaryContainer,
    background = PaperBackground,
    onBackground = InkOnSurface,
    surface = PaperSurface,
    onSurface = InkOnSurface,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = GraphiteOnSurfaceVariant,
    surfaceContainerLowest = SurfaceContainerLowest,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SurfaceContainerHighest,
    outline = OutlineStone,
    outlineVariant = OutlineHairline,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val DefaultDarkColorScheme = darkColorScheme(
    primary = IvoryPrimaryDark,
    onPrimary = IvoryOnPrimaryDark,
    primaryContainer = IvoryPrimaryContainerDark,
    onPrimaryContainer = IvoryOnPrimaryContainerDark,
    secondary = TerracottaSecondaryDark,
    onSecondary = TerracottaOnSecondaryDark,
    secondaryContainer = TerracottaSecondaryContainerDark,
    onSecondaryContainer = TerracottaOnSecondaryContainerDark,
    tertiary = SageTertiaryDark,
    onTertiary = SageOnTertiaryDark,
    tertiaryContainer = SageTertiaryContainerDark,
    onTertiaryContainer = SageOnTertiaryContainerDark,
    background = ObsidianBackground,
    onBackground = ParchmentOnSurfaceDark,
    surface = ObsidianSurface,
    onSurface = ParchmentOnSurfaceDark,
    surfaceVariant = NightSurfaceContainer,
    onSurfaceVariant = WarmStoneOnSurfaceVariantDark,
    surfaceContainerLowest = NightSurfaceLowest,
    surfaceContainerLow = NightSurfaceLow,
    surfaceContainer = NightSurfaceContainer,
    surfaceContainerHigh = NightSurfaceHigh,
    surfaceContainerHighest = NightSurfaceHighest,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorCrimsonDark,
    onError = Color(0xFF3E0B0A),
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

private fun paletteColorScheme(palette: AppThemePalette, darkTheme: Boolean): ColorScheme =
    when (palette) {
        AppThemePalette.COBALT_PARCHMENT ->
            if (darkTheme) DefaultDarkColorScheme else DefaultLightColorScheme

        AppThemePalette.ANTIQUE_PARCHMENT -> if (darkTheme) {
            DefaultDarkColorScheme.copy(
                primary = Color(0xFFD9B282),
                onPrimary = Color(0xFF24160A),
                primaryContainer = Color(0xFF33251A),
                onPrimaryContainer = Color(0xFFF5E6D3),
                secondary = Color(0xFFC2835B),
                secondaryContainer = Color(0xFF332319),
                background = Color(0xFF15120F),
                surface = Color(0xFF15120F),
                surfaceContainerLowest = Color(0xFF1C1814),
                surfaceContainerLow = Color(0xFF221D18),
                surfaceContainer = Color(0xFF2A241E),
                surfaceContainerHigh = Color(0xFF332C25),
                surfaceContainerHighest = Color(0xFF3D342C),
                outlineVariant = Color(0xFF383028),
            )
        } else {
            DefaultLightColorScheme.copy(
                primary = Color(0xFF5C3A21),
                onPrimary = Color(0xFFFFFBF5),
                primaryContainer = Color(0xFFEDE0CE),
                onPrimaryContainer = Color(0xFF331D0D),
                secondary = Color(0xFF9E5A34),
                secondaryContainer = Color(0xFFF3E2D4),
                background = Color(0xFFF5EFE4),
                surface = Color(0xFFF5EFE4),
                surfaceContainerLowest = Color(0xFFFFFDF9),
                surfaceContainerLow = Color(0xFFEDE4D4),
                surfaceContainer = Color(0xFFE5DAC6),
                surfaceContainerHigh = Color(0xFFDCCEB6),
                outlineVariant = Color(0xFFD8CBB5),
            )
        }

        AppThemePalette.EMERALD_LIBRARY -> if (darkTheme) {
            DefaultDarkColorScheme.copy(
                primary = Color(0xFF8AB8A5),
                onPrimary = Color(0xFF0E2119),
                primaryContainer = Color(0xFF1D3028),
                onPrimaryContainer = Color(0xFFD9EDE4),
                secondary = Color(0xFFC7A46B),
                secondaryContainer = Color(0xFF2D271C),
                background = Color(0xFF111513),
                surface = Color(0xFF111513),
                surfaceContainerLowest = Color(0xFF171C19),
                surfaceContainerLow = Color(0xFF1D2420),
                surfaceContainer = Color(0xFF232C27),
                surfaceContainerHigh = Color(0xFF2B3530),
                surfaceContainerHighest = Color(0xFF34403A),
                outlineVariant = Color(0xFF2C3832),
            )
        } else {
            DefaultLightColorScheme.copy(
                primary = Color(0xFF1E4638),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFD8E8E1),
                onPrimaryContainer = Color(0xFF0D281F),
                secondary = Color(0xFF8F6A32),
                secondaryContainer = Color(0xFFF2E8D5),
                background = Color(0xFFF4F6F4),
                surface = Color(0xFFF4F6F4),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFEBEFEA),
                surfaceContainer = Color(0xFFE2E8E4),
                surfaceContainerHigh = Color(0xFFD8E0DB),
                outlineVariant = Color(0xFFD0D9D3),
            )
        }

        AppThemePalette.AMOLED_OBSIDIAN -> if (darkTheme) {
            DefaultDarkColorScheme.copy(
                primary = Color(0xFFE8E6E1),
                onPrimary = Color(0xFF0F0F10),
                primaryContainer = Color(0xFF1F1F22),
                onPrimaryContainer = Color(0xFFF4F2ED),
                secondary = Color(0xFFC4A46C),
                secondaryContainer = Color(0xFF242018),
                background = Color(0xFF000000),
                surface = Color(0xFF000000),
                surfaceContainerLowest = Color(0xFF0B0B0D),
                surfaceContainerLow = Color(0xFF121215),
                surfaceContainer = Color(0xFF18181C),
                surfaceContainerHigh = Color(0xFF202025),
                surfaceContainerHighest = Color(0xFF2A2A30),
                outlineVariant = Color(0xFF242429),
            )
        } else {
            DefaultLightColorScheme.copy(
                primary = Color(0xFF18181B),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFE4E4E7),
                onPrimaryContainer = Color(0xFF18181B),
                secondary = Color(0xFF8F6A32),
                background = Color(0xFFFAFAFA),
                surface = Color(0xFFFAFAFA),
                surfaceContainerLow = Color(0xFFF4F4F5),
                surfaceContainer = Color(0xFFE4E4E7),
                outlineVariant = Color(0xFFD4D4D8),
            )
        }

        AppThemePalette.ROSE_EDITORIAL -> if (darkTheme) {
            DefaultDarkColorScheme.copy(
                primary = Color(0xFFD696A4),
                onPrimary = Color(0xFF2C0E16),
                primaryContainer = Color(0xFF361F25),
                onPrimaryContainer = Color(0xFFF7DDE3),
                secondary = Color(0xFFCC9B87),
                secondaryContainer = Color(0xFF33231E),
                background = Color(0xFF161214),
                surface = Color(0xFF161214),
                surfaceContainerLowest = Color(0xFF1D181B),
                surfaceContainerLow = Color(0xFF241E21),
                surfaceContainer = Color(0xFF2C2529),
                surfaceContainerHigh = Color(0xFF362D32),
                surfaceContainerHighest = Color(0xFF41373C),
                outlineVariant = Color(0xFF3A3035),
            )
        } else {
            DefaultLightColorScheme.copy(
                primary = Color(0xFF6E2C3B),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFF2DFE4),
                onPrimaryContainer = Color(0xFF3A121C),
                secondary = Color(0xFF965B4B),
                secondaryContainer = Color(0xFFF4E4DF),
                background = Color(0xFFFAF6F5),
                surface = Color(0xFFFAF6F5),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFF3ECEB),
                surfaceContainer = Color(0xFFEBE1DF),
                surfaceContainerHigh = Color(0xFFE2D6D4),
                outlineVariant = Color(0xFFDACCCE),
            )
        }
    }

val KitaplikShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun KitaplikTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppThemePalette = AppThemePalette.COBALT_PARCHMENT,
    content: @Composable () -> Unit,
) {
    val effectiveDark = if (palette == AppThemePalette.AMOLED_OBSIDIAN) true else darkTheme
    val colorScheme = paletteColorScheme(palette, effectiveDark)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            runCatching {
                val window = (view.context as? Activity)?.window
                if (window != null) {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !effectiveDark
                    controller.isAppearanceLightNavigationBars = !effectiveDark
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = KitaplikShapes,
        content = content,
    )
}
