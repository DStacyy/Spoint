package com.belajar.spoint.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.belajar.spoint.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = PastelGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = PastelGreenSoft,
    onPrimaryContainer = Color(0xFF133822),
    secondary = Color(0xFF6B9E82),
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightOnSurface,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    error = SoftCoral
)

private val DarkColors = darkColorScheme(
    primary = PastelGreenDarkAccent,
    onPrimary = Color(0xFF0E291A),
    primaryContainer = PastelGreenSoftDark,
    onPrimaryContainer = PastelGreenSoft,
    secondary = Color(0xFF7CB896),
    onSecondary = Color(0xFF0E291A),
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    error = SoftCoral
)

@Composable
fun SpointTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}
