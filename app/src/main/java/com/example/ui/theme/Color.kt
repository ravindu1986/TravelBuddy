package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

@Immutable
data class TripPalette(
    val isDark: Boolean,
    val deepOceanBg: Color,
    val twilightNavy: Color,
    val fjordSlate: Color,
    val iceCyan: Color,
    val iceCyanDark: Color,
    val auroraMint: Color,
    val sunsetAmber: Color,
    val coralRose: Color,
    val mistViolet: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassFillStrong: Color,
    val glassBorderLight: Color,
    val glassBorderDim: Color,
    val glassSubtleFill: Color,
    val glassRecessedFill: Color,
    val glassTrackColor: Color,
    val glassChipUnselected: Color,
    val glassInputFocused: Color,
    val glassInputUnfocused: Color,
    val navBarTopBg: Color,
    val navBarBottomBg: Color,
    val navRailBg: Color,
    val backdropOverlayTop: Color,
    val backdropOverlayMid: Color,
    val backdropOverlayBottom: Color,
    val backdropImageAlpha: Float,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val onAccent: Color
)

/** Current frosted-ocean dark theme (default). */
val DarkFrostedPalette = TripPalette(
    isDark = true,
    deepOceanBg = Color(0xFF071426),
    twilightNavy = Color(0xFF0C213D),
    fjordSlate = Color(0xFF133154),
    iceCyan = Color(0xFF38BDF8),
    iceCyanDark = Color(0xFF0284C7),
    auroraMint = Color(0xFF34D399),
    sunsetAmber = Color(0xFFFBBF24),
    coralRose = Color(0xFFFB7185),
    mistViolet = Color(0xFFA78BFA),
    glassFillTop = Color(0x2EFFFFFF),
    glassFillBottom = Color(0x12FFFFFF),
    glassFillStrong = Color(0x38FFFFFF),
    glassBorderLight = Color(0x6BFFFFFF),
    glassBorderDim = Color(0x1CFFFFFF),
    glassSubtleFill = Color(0x18FFFFFF),
    glassRecessedFill = Color(0x38051224),
    glassTrackColor = Color(0x22FFFFFF),
    glassChipUnselected = Color(0x16FFFFFF),
    glassInputFocused = Color(0x16FFFFFF),
    glassInputUnfocused = Color(0x10FFFFFF),
    navBarTopBg = Color(0xD90E233F),
    navBarBottomBg = Color(0xEB08172B),
    navRailBg = Color(0xCC0A1B30),
    backdropOverlayTop = Color(0x6B071426),
    backdropOverlayMid = Color(0x52071426),
    backdropOverlayBottom = Color(0xA6071426),
    backdropImageAlpha = 0.44f,
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFBAE6FD),
    textMuted = Color(0xFF94A3B8),
    onAccent = Color(0xFF071426)
)

/** Crisp glacial-mist light theme with high WCAG readability. */
val LightFrostedPalette = TripPalette(
    isDark = false,
    deepOceanBg = Color(0xFFEBF4FC),
    twilightNavy = Color(0xFFF7FBFF),
    fjordSlate = Color(0xFFD5E9F8),
    iceCyan = Color(0xFF0284C7),
    iceCyanDark = Color(0xFF0369A1),
    auroraMint = Color(0xFF059669),
    sunsetAmber = Color(0xFFD97706),
    coralRose = Color(0xFFE11D48),
    mistViolet = Color(0xFF7C3AED),
    glassFillTop = Color(0xD9FFFFFF),
    glassFillBottom = Color(0x99FFFFFF),
    glassFillStrong = Color(0xECFFFFFF),
    glassBorderLight = Color(0xE6FFFFFF),
    glassBorderDim = Color(0x220F2942),
    glassSubtleFill = Color(0x8AFFFFFF),
    glassRecessedFill = Color(0x120F2942),
    glassTrackColor = Color(0x1E0F2942),
    glassChipUnselected = Color(0xA6FFFFFF),
    glassInputFocused = Color(0xF0FFFFFF),
    glassInputUnfocused = Color(0xBAFFFFFF),
    navBarTopBg = Color(0xF0FFFFFF),
    navBarBottomBg = Color(0xF5EDF6FD),
    navRailBg = Color(0xEEF4F9FE),
    backdropOverlayTop = Color(0xBFEBF4FC),
    backdropOverlayMid = Color(0xADF2F8FE),
    backdropOverlayBottom = Color(0xE0D9EAF7),
    backdropImageAlpha = 0.24f,
    textPrimary = Color(0xFF0B1F36),
    textSecondary = Color(0xFF1D4E7A),
    textMuted = Color(0xFF526B84),
    onAccent = Color(0xFFFFFFFF)
)

internal var activeTripPalette by mutableStateOf(DarkFrostedPalette)

val isDarkThemeActive: Boolean get() = activeTripPalette.isDark

val DeepOceanBg: Color get() = activeTripPalette.deepOceanBg
val TwilightNavy: Color get() = activeTripPalette.twilightNavy
val FjordSlate: Color get() = activeTripPalette.fjordSlate

val IceCyan: Color get() = activeTripPalette.iceCyan
val IceCyanDark: Color get() = activeTripPalette.iceCyanDark
val AuroraMint: Color get() = activeTripPalette.auroraMint
val SunsetAmber: Color get() = activeTripPalette.sunsetAmber
val CoralRose: Color get() = activeTripPalette.coralRose
val MistViolet: Color get() = activeTripPalette.mistViolet

val GlassFillTop: Color get() = activeTripPalette.glassFillTop
val GlassFillBottom: Color get() = activeTripPalette.glassFillBottom
val GlassFillStrong: Color get() = activeTripPalette.glassFillStrong
val GlassBorderLight: Color get() = activeTripPalette.glassBorderLight
val GlassBorderDim: Color get() = activeTripPalette.glassBorderDim

val GlassSubtleFill: Color get() = activeTripPalette.glassSubtleFill
val GlassRecessedFill: Color get() = activeTripPalette.glassRecessedFill
val GlassTrackColor: Color get() = activeTripPalette.glassTrackColor
val GlassChipUnselected: Color get() = activeTripPalette.glassChipUnselected
val GlassInputFocused: Color get() = activeTripPalette.glassInputFocused
val GlassInputUnfocused: Color get() = activeTripPalette.glassInputUnfocused
val NavBarTopBg: Color get() = activeTripPalette.navBarTopBg
val NavBarBottomBg: Color get() = activeTripPalette.navBarBottomBg
val NavRailBg: Color get() = activeTripPalette.navRailBg
val BackdropOverlayTop: Color get() = activeTripPalette.backdropOverlayTop
val BackdropOverlayMid: Color get() = activeTripPalette.backdropOverlayMid
val BackdropOverlayBottom: Color get() = activeTripPalette.backdropOverlayBottom
val BackdropImageAlpha: Float get() = activeTripPalette.backdropImageAlpha

val TextPrimary: Color get() = activeTripPalette.textPrimary
val TextSecondary: Color get() = activeTripPalette.textSecondary
val TextMuted: Color get() = activeTripPalette.textMuted
val OnAccent: Color get() = activeTripPalette.onAccent
