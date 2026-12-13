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
    primary = CoralRose,
    onPrimary = Color.White,
    primaryContainer = BlushContainer,
    onPrimaryContainer = OnBlushContainer,
    secondary = TerracottaAmber,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = SageMint,
    onTertiary = Color.White,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = OnSageContainer,
    background = WarmCream,
    onBackground = EspressoInk,
    surface = ElevatedCardLight,
    onSurface = EspressoInk,
    surfaceVariant = SoftPeachSurface,
    onSurfaceVariant = MutedCocoa,
    outline = WarmDivider,
    outlineVariant = WarmDivider
)

private val DarkColorScheme = darkColorScheme(
    primary = CoralRoseDark,
    onPrimary = DeepCrimson,
    primaryContainer = Color(0xFF63192B),
    onPrimaryContainer = BlushContainer,
    secondary = Color(0xFFFFB088),
    onSecondary = Color(0xFF4D1F08),
    secondaryContainer = Color(0xFF5A2A15),
    onSecondaryContainer = TerracottaContainer,
    tertiary = Color(0xFF6ED4B9),
    onTertiary = Color(0xFF06382C),
    tertiaryContainer = Color(0xFF154E40),
    onTertiaryContainer = SageContainer,
    background = DarkPlumBg,
    onBackground = SoftCreamInk,
    surface = DarkPlumSurface,
    onSurface = SoftCreamInk,
    surfaceVariant = DarkPlumSurfaceHigh,
    onSurfaceVariant = SoftMauveMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutline
)

val RentPalShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RentPalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RentPalTypography,
        shapes = RentPalShapes,
        content = content
    )
}
