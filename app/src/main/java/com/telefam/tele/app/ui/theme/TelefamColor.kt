package com.telefam.tele.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light mode Telefam palette matching reference asset
val TelefamCrimson = Color(0xFFD90416)
val TelefamCrimsonDeep = Color(0xFFA8000C)
val TelefamCrimsonBright = Color(0xFFFF3B49)
val TelefamEmeraldBright = Color(0xFF28F04D)
val TelefamEmeraldMid = Color(0xFF00B82B)
val TelefamEmeraldDark = Color(0xFF005C14)
val TelefamEmeraldGlow = Color(0xFF00E640)
val TelefamInputBorderGreen = Color(0xFF2E9E44)
val TelefamLightCanvas = Color(0xFFFFFFFF)
val TelefamLightCard = Color(0xFFFFFFFF)
val TelefamLightTextPrimary = Color(0xFF1A2233)
val TelefamLightTextSecondary = Color(0xFF333D4F)
val TelefamLightHint = Color(0xFF7D8696)
val TelefamLightDivider = Color(0xFFD0D5DD)

// Dark mode Telefam palette preserving exact brand contrast & glow
val TelefamDarkCanvas = Color(0xFF0D1016)
val TelefamDarkCard = Color(0xFF161B24)
val TelefamDarkTextPrimary = Color(0xFFF3F5FA)
val TelefamDarkTextSecondary = Color(0xFFBCC4D4)
val TelefamDarkHint = Color(0xFF7D8799)
val TelefamDarkDivider = Color(0xFF2D3545)
val TelefamDarkInputSurface = Color(0xFF1D232E)

@Immutable
data class TelefamExtendedColors(
    val canvasBackground: Color,
    val cardBackground: Color,
    val inputSurface: Color,
    val headingCrimson: Color,
    val brandCrimson: Color,
    val waveTopStart: Color,
    val waveTopEnd: Color,
    val buttonGradientTop: Color,
    val buttonGradientBottom: Color,
    val emeraldGlow: Color,
    val emeraldBezelLight: Color,
    val emeraldBezelMid: Color,
    val emeraldBezelDark: Color,
    val inputGreenBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textHint: Color,
    val dividerColor: Color,
    val googleButtonSurface: Color,
    val googleButtonBorder: Color,
    val errorSurface: Color,
    val errorText: Color,
    val homeHeaderCrimson: Color,
    val homeBodySurface: Color,
    val homeSearchPillSurface: Color,
    val homeSearchText: Color,
    val homeThemePillSurface: Color,
    val homeThemePillBorder: Color,
    val homeThemePillText: Color,
    val homeThemePillIcon: Color,
    val homeBottomBarSurface: Color,
    val homeNavInactive: Color,
    val homeIconBadgeBg: Color,
    val homeMutedText: Color
)

val LightTelefamExtendedColors = TelefamExtendedColors(
    canvasBackground = TelefamLightCanvas,
    cardBackground = TelefamLightCard,
    inputSurface = Color(0xFFFFFFFF),
    headingCrimson = Color(0xFFD50014),
    brandCrimson = TelefamCrimson,
    waveTopStart = Color(0xFFE60B17),
    waveTopEnd = Color(0xFFC2000E),
    buttonGradientTop = Color(0xFFE60B17),
    buttonGradientBottom = Color(0xFFB0000B),
    emeraldGlow = TelefamEmeraldGlow,
    emeraldBezelLight = TelefamEmeraldBright,
    emeraldBezelMid = TelefamEmeraldMid,
    emeraldBezelDark = TelefamEmeraldDark,
    inputGreenBorder = TelefamInputBorderGreen,
    textPrimary = TelefamLightTextPrimary,
    textSecondary = TelefamLightTextSecondary,
    textHint = TelefamLightHint,
    dividerColor = TelefamLightDivider,
    googleButtonSurface = Color(0xFFFFFFFF),
    googleButtonBorder = Color(0xFFD0D5DD),
    errorSurface = Color(0xFFFFECEE),
    errorText = Color(0xFFB30012),
    homeHeaderCrimson = Color(0xFFD90416),
    homeBodySurface = Color(0xFFFFFFFF),
    homeSearchPillSurface = Color(0xFFFFFFFF),
    homeSearchText = Color(0xFF6B7280),
    homeThemePillSurface = Color(0xFFFFFFFF),
    homeThemePillBorder = Color(0xFFE9BCC1),
    homeThemePillText = Color(0xFF1A2233),
    homeThemePillIcon = Color(0xFFD90416),
    homeBottomBarSurface = Color(0xFFFFFFFF),
    homeNavInactive = Color(0xFF667085),
    homeIconBadgeBg = Color(0xFFFDECEE),
    homeMutedText = Color(0xFF5D6575)
)

val DarkTelefamExtendedColors = TelefamExtendedColors(
    canvasBackground = TelefamDarkCanvas,
    cardBackground = TelefamDarkCard,
    inputSurface = TelefamDarkInputSurface,
    headingCrimson = TelefamCrimsonBright,
    brandCrimson = TelefamCrimsonBright,
    waveTopStart = Color(0xFFC90614),
    waveTopEnd = Color(0xFF8C000A),
    buttonGradientTop = Color(0xFFE0121E),
    buttonGradientBottom = Color(0xFF9C000B),
    emeraldGlow = Color(0xFF19F04B),
    emeraldBezelLight = Color(0xFF31FA59),
    emeraldBezelMid = Color(0xFF00A826),
    emeraldBezelDark = Color(0xFF004710),
    inputGreenBorder = Color(0xFF2FBF4B),
    textPrimary = TelefamDarkTextPrimary,
    textSecondary = TelefamDarkTextSecondary,
    textHint = TelefamDarkHint,
    dividerColor = TelefamDarkDivider,
    googleButtonSurface = Color(0xFF1F2532),
    googleButtonBorder = Color(0xFF384256),
    errorSurface = Color(0xFF3A1318),
    errorText = Color(0xFFFF8A93),
    homeHeaderCrimson = Color(0xFFD10415),
    homeBodySurface = Color(0xFF0E0E10),
    homeSearchPillSurface = Color(0xFF1B1B1E),
    homeSearchText = Color(0xFF9DA3AF),
    homeThemePillSurface = Color(0xFF1D1A1C),
    homeThemePillBorder = Color(0xFF624F53),
    homeThemePillText = Color(0xFFF3F4F6),
    homeThemePillIcon = Color(0xFFD91424),
    homeBottomBarSurface = Color(0xFF17171A),
    homeNavInactive = Color(0xFFA0A5B1),
    homeIconBadgeBg = Color(0xFF2B1215),
    homeMutedText = Color(0xFF9EA3AE)
)

val LocalTelefamColors = staticCompositionLocalOf { LightTelefamExtendedColors }
