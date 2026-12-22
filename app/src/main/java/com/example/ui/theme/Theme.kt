package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FrostedOceanColorScheme = darkColorScheme(
    primary = IceCyan,
    onPrimary = DeepOceanBg,
    primaryContainer = Color(0x3338BDF8),
    onPrimaryContainer = TextPrimary,
    secondary = AuroraMint,
    onSecondary = DeepOceanBg,
    secondaryContainer = Color(0x2E34D399),
    onSecondaryContainer = TextPrimary,
    tertiary = SunsetAmber,
    onTertiary = DeepOceanBg,
    tertiaryContainer = Color(0x2EFBBF24),
    onTertiaryContainer = TextPrimary,
    error = CoralRose,
    onError = DeepOceanBg,
    background = DeepOceanBg,
    onBackground = TextPrimary,
    surface = TwilightNavy,
    onSurface = TextPrimary,
    surfaceVariant = Color(0x26FFFFFF),
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderLight,
    outlineVariant = GlassBorderDim
)

val TripBuddyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TripBuddyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FrostedOceanColorScheme,
        typography = TripBuddyTypography,
        shapes = TripBuddyShapes,
        content = content
    )
}
