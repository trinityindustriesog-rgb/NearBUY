package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = RoyalBlueSecondary,
    onSecondary = Color.White,
    secondaryContainer = RoyalBlueContainer,
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = NavyInk,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE2E8F0),
    onTertiaryContainer = NavyInk,
    background = LightBackground,
    onBackground = NavyInk,
    surface = LightSurface,
    onSurface = NavyInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = SlateMuted,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = StatusOutOfStock,
    onError = Color.White,
    errorContainer = StatusOutOfStockBg,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = Color(0xFF032E20),
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = RoyalBlueLight,
    onSecondary = Color(0xFF0C224A),
    secondaryContainer = RoyalBlueDarkContainer,
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFF93C5FD),
    onTertiary = MidnightBgDark,
    background = MidnightBgDark,
    onBackground = DarkTextPrimary,
    surface = MidnightCardDark,
    onSurface = DarkTextPrimary,
    surfaceVariant = NavySurfaceDark,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF193048),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA)
)

val NearbuyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NearbuyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = NearbuyShapes,
        content = content
    )
}
