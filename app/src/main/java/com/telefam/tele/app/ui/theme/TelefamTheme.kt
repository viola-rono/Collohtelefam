package com.telefam.tele.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.telefam.tele.app.data.TelefamThemeMode

private val TelefamDarkColorScheme = darkColorScheme(
    primary = TelefamCrimsonBright,
    onPrimary = Color.White,
    secondary = TelefamEmeraldBright,
    onSecondary = Color.Black,
    background = TelefamDarkCanvas,
    onBackground = TelefamDarkTextPrimary,
    surface = TelefamDarkCard,
    onSurface = TelefamDarkTextPrimary,
    surfaceVariant = TelefamDarkInputSurface,
    onSurfaceVariant = TelefamDarkTextSecondary,
    outline = TelefamDarkDivider
)

private val TelefamLightColorScheme = lightColorScheme(
    primary = TelefamCrimson,
    onPrimary = Color.White,
    secondary = TelefamEmeraldMid,
    onSecondary = Color.White,
    background = TelefamLightCanvas,
    onBackground = TelefamLightTextPrimary,
    surface = TelefamLightCard,
    onSurface = TelefamLightTextPrimary,
    surfaceVariant = Color(0xFFF6F7FA),
    onSurfaceVariant = TelefamLightTextSecondary,
    outline = TelefamLightDivider
)

val LocalTelefamIsDark = staticCompositionLocalOf { false }

@Composable
fun TelefamTheme(
    themeMode: TelefamThemeMode = TelefamThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        TelefamThemeMode.SYSTEM -> systemDark
        TelefamThemeMode.LIGHT -> false
        TelefamThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) TelefamDarkColorScheme else TelefamLightColorScheme
    val extendedColors = if (darkTheme) DarkTelefamExtendedColors else LightTelefamExtendedColors

    CompositionLocalProvider(
        LocalTelefamColors provides extendedColors,
        LocalTelefamIsDark provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TelefamTypography,
            content = content
        )
    }
}
