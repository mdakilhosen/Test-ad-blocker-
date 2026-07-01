package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF00315C),
    secondary = DarkSecondary,
    onSecondary = Color(0xFF003354),
    tertiary = DarkTertiary,
    onTertiary = Color(0xFF690005),
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = SurfaceVariantColor,
    onSurfaceVariant = OnSurfaceVariantColor,
    outline = OutlineColor,
    primaryContainer = SurfaceVariantColor,
    onPrimaryContainer = DarkPrimary,
    secondaryContainer = SurfaceVariantColor,
    onSecondaryContainer = DarkSecondary,
    tertiaryContainer = SurfaceVariantColor,
    onTertiaryContainer = DarkTertiary
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color(0xFF00315C),
    secondary = LightSecondary,
    onSecondary = Color(0xFF003354),
    tertiary = LightTertiary,
    onTertiary = Color(0xFF690005),
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = SurfaceVariantColor,
    onSurfaceVariant = OnSurfaceVariantColor,
    outline = OutlineColor,
    primaryContainer = SurfaceVariantColor,
    onPrimaryContainer = LightPrimary,
    secondaryContainer = SurfaceVariantColor,
    onSecondaryContainer = LightSecondary,
    tertiaryContainer = SurfaceVariantColor,
    onTertiaryContainer = LightTertiary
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
