package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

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
    primaryContainer = RoyalAmethyst,
    onPrimaryContainer = Color.White,
    secondary = WarmSand,
    onSecondary = DeepPlum,
    secondaryContainer = DarkPlumCard,
    onSecondaryContainer = DarkPorcelainInk,
    tertiary = ElectricLemon,
    onTertiary = DeepPlum,
    tertiaryContainer = Color(0xFF475013),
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
    errorContainer = Color(0xFF6B1E18),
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
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TroveDarkColorScheme else TroveLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TroveTypography,
        shapes = TroveShapes,
        content = content
    )
}
