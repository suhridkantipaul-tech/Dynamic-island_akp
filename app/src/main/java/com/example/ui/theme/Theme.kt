package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = AppleBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0A84FF).copy(alpha = 0.18f),
    onPrimaryContainer = Color(0xFFD6EAFF),
    secondary = AppleGreen,
    onSecondary = Color.Black,
    background = DarkBackground,
    onBackground = Color.White,
    surface = DarkSurface,
    onSurface = Color.White,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = IslandTextSecondary,
    outline = DarkSeparator
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF007AFF).copy(alpha = 0.14f),
    onPrimaryContainer = Color(0xFF004A99),
    secondary = Color(0xFF34C759),
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = Color(0xFF000000),
    surface = LightSurface,
    onSurface = Color(0xFF000000),
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = Color(0xFF6C6C70),
    outline = LightSeparator
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
