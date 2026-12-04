package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val key: String, val label: String) {
    SYSTEM("SYSTEM", "System"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark");

    companion object {
        fun fromKey(raw: String?): AppThemeMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

@Immutable
data class TroveSemanticColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val card: Color,
    val border: Color,
    val inkPrimary: Color,
    val inkMuted: Color,
    val accentPrimary: Color,
    val accentSoft: Color,
    val lemon: Color,
    val lemonSoft: Color,
    val lemonInk: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val alert: Color,
    val alertSoft: Color
)

private val LightSemanticColors = TroveSemanticColors(
    isDark = false,
    canvas = PorcelainBeige,
    surface = PorcelainSurface,
    card = PorcelainCard,
    border = SandBorder,
    inkPrimary = DeepPlum,
    inkMuted = MutedPlum,
    accentPrimary = RoyalAmethyst,
    accentSoft = HeatherSoft,
    lemon = ElectricLemon,
    lemonSoft = ElectricLemonSoft,
    lemonInk = DeepPlum,
    success = SageSuccess,
    successSoft = SageSoft,
    warning = AmberEstimate,
    warningSoft = AmberSoft,
    alert = TerracottaAlert,
    alertSoft = TerracottaSoft
)

private val DarkSemanticColors = TroveSemanticColors(
    isDark = true,
    canvas = DarkPlumBackground,
    surface = DarkPlumSurface,
    card = DarkPlumCard,
    border = DarkPlumOutline,
    inkPrimary = DarkPorcelainInk,
    inkMuted = DarkMutedLavender,
    accentPrimary = HeatherPurple,
    accentSoft = Color(0xFF3E2958),
    lemon = ElectricLemon,
    lemonSoft = Color(0xFF3A4114),
    lemonInk = DeepPlum,
    success = Color(0xFF8BE0A8),
    successSoft = Color(0xFF1D3B2B),
    warning = Color(0xFFFFC978),
    warningSoft = Color(0xFF422C12),
    alert = Color(0xFFFF8A80),
    alertSoft = Color(0xFF4C1C1B)
)

val LocalTroveColors = staticCompositionLocalOf { LightSemanticColors }

private val TroveLightColorScheme = lightColorScheme(
    primary = RoyalAmethyst,
    onPrimary = Color.White,
    primaryContainer = HeatherSoft,
    onPrimaryContainer = DeepPlum,
    secondary = HeatherPurple,
    onSecondary = Color.White,
    secondaryContainer = PorcelainElevated,
    onSecondaryContainer = DeepPlum,
    tertiary = ElectricLemon,
    onTertiary = DeepPlum,
    tertiaryContainer = ElectricLemonSoft,
    onTertiaryContainer = DeepPlum,
    background = PorcelainBeige,
    onBackground = DeepPlum,
    surface = PorcelainSurface,
    onSurface = DeepPlum,
    surfaceVariant = PorcelainCard,
    onSurfaceVariant = MutedPlum,
    surfaceContainerLowest = Color(0xFFFFFBF7),
    surfaceContainerLow = PorcelainSurface,
    surfaceContainer = PorcelainCard,
    surfaceContainerHigh = PorcelainElevated,
    outline = WarmSand,
    outlineVariant = SandBorder,
    error = TerracottaAlert,
    onError = Color.White,
    errorContainer = TerracottaSoft,
    onErrorContainer = TerracottaAlert
)

private val TroveDarkColorScheme = darkColorScheme(
    primary = HeatherPurple,
    onPrimary = DeepPlum,
    primaryContainer = Color(0xFF3E2958),
    onPrimaryContainer = DarkPorcelainInk,
    secondary = WarmSand,
    onSecondary = DeepPlum,
    secondaryContainer = DarkPlumCard,
    onSecondaryContainer = DarkPorcelainInk,
    tertiary = ElectricLemon,
    onTertiary = DeepPlum,
    tertiaryContainer = Color(0xFF3A4114),
    onTertiaryContainer = ElectricLemonSoft,
    background = DarkPlumBackground,
    onBackground = DarkPorcelainInk,
    surface = DarkPlumSurface,
    onSurface = DarkPorcelainInk,
    surfaceVariant = DarkPlumCard,
    onSurfaceVariant = DarkMutedLavender,
    surfaceContainerLowest = Color(0xFF150E1B),
    surfaceContainerLow = DarkPlumSurface,
    surfaceContainer = DarkPlumCard,
    surfaceContainerHigh = Color(0xFF3E2C4C),
    outline = DarkPlumOutline,
    outlineVariant = DarkPlumOutline,
    error = Color(0xFFFF8A80),
    onError = Color(0xFF4A0F0A),
    errorContainer = Color(0xFF4C1C1B),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val TroveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TroveTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) TroveDarkColorScheme else TroveLightColorScheme
    val semanticColors = if (useDark) DarkSemanticColors else LightSemanticColors
    CompositionLocalProvider(LocalTroveColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TroveTypography,
            shapes = TroveShapes,
            content = content
        )
    }
}
