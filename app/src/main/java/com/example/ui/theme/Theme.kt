package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FrostedOceanDarkColorScheme = darkColorScheme(
    primary = DarkFrostedPalette.iceCyan,
    onPrimary = DarkFrostedPalette.onAccent,
    primaryContainer = Color(0x3338BDF8),
    onPrimaryContainer = DarkFrostedPalette.textPrimary,
    secondary = DarkFrostedPalette.auroraMint,
    onSecondary = DarkFrostedPalette.onAccent,
    secondaryContainer = Color(0x2E34D399),
    onSecondaryContainer = DarkFrostedPalette.textPrimary,
    tertiary = DarkFrostedPalette.sunsetAmber,
    onTertiary = DarkFrostedPalette.onAccent,
    tertiaryContainer = Color(0x2EFBBF24),
    onTertiaryContainer = DarkFrostedPalette.textPrimary,
    error = DarkFrostedPalette.coralRose,
    onError = DarkFrostedPalette.onAccent,
    background = DarkFrostedPalette.deepOceanBg,
    onBackground = DarkFrostedPalette.textPrimary,
    surface = DarkFrostedPalette.twilightNavy,
    onSurface = DarkFrostedPalette.textPrimary,
    surfaceVariant = Color(0x26FFFFFF),
    onSurfaceVariant = DarkFrostedPalette.textSecondary,
    outline = DarkFrostedPalette.glassBorderLight,
    outlineVariant = DarkFrostedPalette.glassBorderDim
)

private val GlacialMistLightColorScheme = lightColorScheme(
    primary = LightFrostedPalette.iceCyan,
    onPrimary = LightFrostedPalette.onAccent,
    primaryContainer = Color(0x240284C7),
    onPrimaryContainer = LightFrostedPalette.textPrimary,
    secondary = LightFrostedPalette.auroraMint,
    onSecondary = LightFrostedPalette.onAccent,
    secondaryContainer = Color(0x20059669),
    onSecondaryContainer = LightFrostedPalette.textPrimary,
    tertiary = LightFrostedPalette.sunsetAmber,
    onTertiary = LightFrostedPalette.onAccent,
    tertiaryContainer = Color(0x22D97706),
    onTertiaryContainer = LightFrostedPalette.textPrimary,
    error = LightFrostedPalette.coralRose,
    onError = LightFrostedPalette.onAccent,
    background = LightFrostedPalette.deepOceanBg,
    onBackground = LightFrostedPalette.textPrimary,
    surface = LightFrostedPalette.twilightNavy,
    onSurface = LightFrostedPalette.textPrimary,
    surfaceVariant = Color(0x140F2942),
    onSurfaceVariant = LightFrostedPalette.textSecondary,
    outline = Color(0x470F2942),
    outlineVariant = LightFrostedPalette.glassBorderDim
)

val TripBuddyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TripBuddyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val targetPalette = if (darkTheme) DarkFrostedPalette else LightFrostedPalette
    // Update immediately during composition so first frame uses the selected theme without flashing
    if (activeTripPalette.isDark != targetPalette.isDark) {
        activeTripPalette = targetPalette
    }
    SideEffect {
        activeTripPalette = targetPalette
    }

    MaterialTheme(
        colorScheme = if (darkTheme) FrostedOceanDarkColorScheme else GlacialMistLightColorScheme,
        typography = TripBuddyTypography,
        shapes = TripBuddyShapes,
        content = content
    )
}
