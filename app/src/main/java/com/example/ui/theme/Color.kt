package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.model.AccentPalette

// Emerald Sanctuary (Default)
private val EmeraldLight = lightColorScheme(
    primary = Color(0xFF0F5C4A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEEE3),
    onPrimaryContainer = Color(0xFF002119),
    secondary = Color(0xFFB58632),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBE9C6),
    onSecondaryContainer = Color(0xFF311F00),
    tertiary = Color(0xFF2B6777),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFBF8F3),
    onBackground = Color(0xFF191C1B),
    surface = Color(0xFFFBF8F3),
    onSurface = Color(0xFF191C1B),
    surfaceVariant = Color(0xFFEDE7DC),
    onSurfaceVariant = Color(0xFF474E4B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F2EA),
    surfaceContainer = Color(0xFFF0EBE1),
    surfaceContainerHigh = Color(0xFFEAE4D9),
    surfaceContainerHighest = Color(0xFFE4DDD1),
    outline = Color(0xFF737A76),
    outlineVariant = Color(0xFFC9C4B9)
)

private val EmeraldDark = darkColorScheme(
    primary = Color(0xFF66D1B4),
    onPrimary = Color(0xFF00382B),
    primaryContainer = Color(0xFF0C4C3D),
    onPrimaryContainer = Color(0xFFBDF2E2),
    secondary = Color(0xFFE2BE73),
    onSecondary = Color(0xFF3E2D00),
    secondaryContainer = Color(0xFF563F08),
    onSecondaryContainer = Color(0xFFFDE8BE),
    tertiary = Color(0xFF8CCCE0),
    onTertiary = Color(0xFF003642),
    background = Color(0xFF0E1614),
    onBackground = Color(0xFFE2E5E2),
    surface = Color(0xFF0E1614),
    onSurface = Color(0xFFE2E5E2),
    surfaceVariant = Color(0xFF202B28),
    onSurfaceVariant = Color(0xFFB7C2BD),
    surfaceContainerLowest = Color(0xFF090F0E),
    surfaceContainerLow = Color(0xFF141E1B),
    surfaceContainer = Color(0xFF192421),
    surfaceContainerHigh = Color(0xFF222E2A),
    surfaceContainerHighest = Color(0xFF2C3934),
    outline = Color(0xFF7E8B86),
    outlineVariant = Color(0xFF313F3A)
)

// Sapphire Night
private val SapphireLight = lightColorScheme(
    primary = Color(0xFF1B4F72),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD0E6F7),
    onPrimaryContainer = Color(0xFF06253A),
    secondary = Color(0xFFC08E3B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBE9C8),
    onSecondaryContainer = Color(0xFF342000),
    background = Color(0xFFF8F9FC),
    onBackground = Color(0xFF181C21),
    surface = Color(0xFFF8F9FC),
    onSurface = Color(0xFF181C21),
    surfaceVariant = Color(0xFFE3E8F0),
    onSurfaceVariant = Color(0xFF454D57),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F4F9),
    surfaceContainer = Color(0xFFECEFF6),
    surfaceContainerHigh = Color(0xFFE5E9F1),
    surfaceContainerHighest = Color(0xFFDFE4EC),
    outlineVariant = Color(0xFFC3CBD6)
)

private val SapphireDark = darkColorScheme(
    primary = Color(0xFF82C4F0),
    onPrimary = Color(0xFF00344E),
    primaryContainer = Color(0xFF164362),
    onPrimaryContainer = Color(0xFFCBE7FB),
    secondary = Color(0xFFE4C079),
    onSecondary = Color(0xFF3E2D00),
    secondaryContainer = Color(0xFF563F08),
    onSecondaryContainer = Color(0xFFFCE8C1),
    background = Color(0xFF0D141C),
    onBackground = Color(0xFFE1E5EC),
    surface = Color(0xFF0D141C),
    onSurface = Color(0xFFE1E5EC),
    surfaceVariant = Color(0xFF1C2632),
    onSurfaceVariant = Color(0xFFB3C0CF),
    surfaceContainerLow = Color(0xFF131C26),
    surfaceContainer = Color(0xFF18222D),
    surfaceContainerHigh = Color(0xFF212C39),
    surfaceContainerHighest = Color(0xFF2A3646),
    outlineVariant = Color(0xFF313F50)
)

// Desert Gold / Amber
private val AmberLight = lightColorScheme(
    primary = Color(0xFF8E5B13),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE5B8),
    onPrimaryContainer = Color(0xFF2F1B00),
    secondary = Color(0xFF1D6252),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFECE3),
    onSecondaryContainer = Color(0xFF04261E),
    background = Color(0xFFFDF9F1),
    onBackground = Color(0xFF1E1B16),
    surface = Color(0xFFFDF9F1),
    onSurface = Color(0xFF1E1B16),
    surfaceVariant = Color(0xFFEFE7D8),
    onSurfaceVariant = Color(0xFF4F473B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F3E8),
    surfaceContainer = Color(0xFFF2ECE0),
    surfaceContainerHigh = Color(0xFFECE4D6),
    surfaceContainerHighest = Color(0xFFE5DCCD),
    outlineVariant = Color(0xFFCDC2AF)
)

private val AmberDark = darkColorScheme(
    primary = Color(0xFFF2C273),
    onPrimary = Color(0xFF442A00),
    primaryContainer = Color(0xFF664005),
    onPrimaryContainer = Color(0xFFFFE4B5),
    secondary = Color(0xFF79D4BC),
    onSecondary = Color(0xFF00382B),
    secondaryContainer = Color(0xFF114D3F),
    onSecondaryContainer = Color(0xFFC8F3E7),
    background = Color(0xFF16130E),
    onBackground = Color(0xFFE9E2D8),
    surface = Color(0xFF16130E),
    onSurface = Color(0xFFE9E2D8),
    surfaceVariant = Color(0xFF2B251B),
    onSurfaceVariant = Color(0xFFC5BAA9),
    surfaceContainerLow = Color(0xFF1E1A13),
    surfaceContainer = Color(0xFF241F17),
    surfaceContainerHigh = Color(0xFF2F281E),
    surfaceContainerHighest = Color(0xFF393226),
    outlineVariant = Color(0xFF433B2E)
)

// Dawn Terracotta
private val TerracottaLight = lightColorScheme(
    primary = Color(0xFF934232),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCD3),
    onPrimaryContainer = Color(0xFF3A0B03),
    secondary = Color(0xFF1E5D50),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDECE4),
    onSecondaryContainer = Color(0xFF04261E),
    background = Color(0xFFFCF7F5),
    onBackground = Color(0xFF201A19),
    surface = Color(0xFFFCF7F5),
    onSurface = Color(0xFF201A19),
    surfaceVariant = Color(0xFFF1E3DE),
    onSurfaceVariant = Color(0xFF53433E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F0ED),
    surfaceContainer = Color(0xFFF1E8E4),
    surfaceContainerHigh = Color(0xFFEBE0DC),
    surfaceContainerHighest = Color(0xFFE4D8D4),
    outlineVariant = Color(0xFFD2BFB8)
)

private val TerracottaDark = darkColorScheme(
    primary = Color(0xFFFFB5A4),
    onPrimary = Color(0xFF56180B),
    primaryContainer = Color(0xFF742C1D),
    onPrimaryContainer = Color(0xFFFFDBD3),
    secondary = Color(0xFF7AD3BC),
    onSecondary = Color(0xFF00382B),
    secondaryContainer = Color(0xFF114D3F),
    onSecondaryContainer = Color(0xFFC9F2E7),
    background = Color(0xFF181110),
    onBackground = Color(0xFFECE0DD),
    surface = Color(0xFF181110),
    onSurface = Color(0xFFECE0DD),
    surfaceVariant = Color(0xFF2F2320),
    onSurfaceVariant = Color(0xFFCEBAB4),
    surfaceContainerLow = Color(0xFF201816),
    surfaceContainer = Color(0xFF271E1C),
    surfaceContainerHigh = Color(0xFF322724),
    surfaceContainerHighest = Color(0xFF3D312D),
    outlineVariant = Color(0xFF473732)
)

fun colorSchemeFor(palette: AccentPalette, darkTheme: Boolean): ColorScheme = when (palette) {
    AccentPalette.EMERALD -> if (darkTheme) EmeraldDark else EmeraldLight
    AccentPalette.SAPPHIRE -> if (darkTheme) SapphireDark else SapphireLight
    AccentPalette.AMBER -> if (darkTheme) AmberDark else AmberLight
    AccentPalette.TERRACOTTA -> if (darkTheme) TerracottaDark else TerracottaLight
}

fun paletteSwatchColor(palette: AccentPalette): Color = when (palette) {
    AccentPalette.EMERALD -> Color(0xFF0F5C4A)
    AccentPalette.SAPPHIRE -> Color(0xFF1B4F72)
    AccentPalette.AMBER -> Color(0xFF8E5B13)
    AccentPalette.TERRACOTTA -> Color(0xFF934232)
}
