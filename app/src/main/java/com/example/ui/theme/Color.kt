package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Nytheron Library Palette — derived directly from the N-book logo mark
// Left wing: Electric Sky Cyan (#359DDA) -> Royal Cobalt (#3869CA) -> Indigo (#3854AF)
// Right wing: Sunset Peach (#F49272) -> Coral Rose (#E16870) -> Deep Berry (#B24972)

val NytheronBrandCyan = Color(0xFF359DDA)
val NytheronBrandCobalt = Color(0xFF3869CA)
val NytheronBrandIndigo = Color(0xFF3854AF)
val NytheronBrandCoral = Color(0xFFE16870)
val NytheronBrandPeach = Color(0xFFF49272)
val NytheronBrandBerry = Color(0xFFB24972)

val NytheronBrandGradientColors = listOf(
    NytheronBrandCyan,
    NytheronBrandCobalt,
    NytheronBrandCoral,
    NytheronBrandPeach,
)

// Light Theme ("Gün Işığı" — Crisp Porcelain & Cobalt/Coral)
val CobaltPrimary = Color(0xFF2B5FC7)
val CobaltOnPrimary = Color(0xFFFFFFFF)
val CobaltPrimaryContainer = Color(0xFFE1ECFF)
val CobaltOnPrimaryContainer = Color(0xFF102A63)

val CoralSecondary = Color(0xFFD95663)
val CoralOnSecondary = Color(0xFFFFFFFF)
val CoralSecondaryContainer = Color(0xFFFDE7EA)
val CoralOnSecondaryContainer = Color(0xFF631A23)

val CyanTertiary = Color(0xFF1E8AC0)
val CyanOnTertiary = Color(0xFFFFFFFF)
val CyanTertiaryContainer = Color(0xFFDCF2FC)
val CyanOnTertiaryContainer = Color(0xFF0A3952)

val PorcelainBackground = Color(0xFFF4F7FC)
val PorcelainSurface = Color(0xFFF4F7FC)
val SurfaceContainerLowest = Color(0xFFFFFFFF)
val SurfaceContainerLow = Color(0xFFEDF2F9)
val SurfaceContainer = Color(0xFFE3EAF4)
val SurfaceContainerHigh = Color(0xFFD8E2EF)
val SurfaceContainerHighest = Color(0xFFCFD9E8)

val InkOnSurface = Color(0xFF101828)
val SlateOnSurfaceVariant = Color(0xFF4E5B70)
val OutlineStone = Color(0xFF7B889E)
val OutlineLinen = Color(0xFFD5DFEC)

val ErrorCrimson = Color(0xFFC62839)
val ErrorContainerLight = Color(0xFFFFE5E8)
val OnErrorContainerLight = Color(0xFF4D0B14)

// Dark Theme ("Gece Safir" — Deep Midnight Sapphire & Luminous Sky/Coral)
val CobaltPrimaryDark = Color(0xFF76AEFF)
val CobaltOnPrimaryDark = Color(0xFF08224E)
val CobaltPrimaryContainerDark = Color(0xFF193568)
val CobaltOnPrimaryContainerDark = Color(0xFFDAE8FF)

val CoralSecondaryDark = Color(0xFFF48E94)
val CoralOnSecondaryDark = Color(0xFF56151E)
val CoralSecondaryContainerDark = Color(0xFF5A222C)
val CoralOnSecondaryContainerDark = Color(0xFFFFDADE)

val CyanTertiaryDark = Color(0xFF62C5EB)
val CyanOnTertiaryDark = Color(0xFF053349)
val CyanTertiaryContainerDark = Color(0xFF113F57)
val CyanOnTertiaryContainerDark = Color(0xFFD2F1FC)

val SapphireBackground = Color(0xFF0B1020)
val SapphireSurface = Color(0xFF0B1020)
val NightSurfaceLowest = Color(0xFF070B17)
val NightSurfaceLow = Color(0xFF121A2E)
val NightSurfaceContainer = Color(0xFF18223A)
val NightSurfaceHigh = Color(0xFF202C49)
val NightSurfaceHighest = Color(0xFF293758)

val IceOnSurfaceDark = Color(0xFFEEF3FA)
val CoolGrayOnSurfaceVariantDark = Color(0xFFA2B1C9)
val OutlineDark = Color(0xFF647494)
val OutlineVariantDark = Color(0xFF293654)

// Accent tokens for custom lists and book placeholders
val StarGold = Color(0xFFF09D3C)
val AccentSlateBlue = Color(0xFF3854AF)
val AccentPlum = Color(0xFFB24972)
val AccentSage = Color(0xFF2795C8)

// Legacy aliases kept strictly to avoid breaking external imports during refactor
val ForestPrimary = CobaltPrimary
val TerracottaSecondary = CoralSecondary
val GoldTertiary = CyanTertiary
