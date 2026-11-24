package com.mamm.mammapps.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// Paleta de marca de Fanplay TV: lima #D4FF3B sobre negro #0B0A0A.
val FlavorColorScheme = darkColorScheme(
    primary = Color(0xFFD4FF3B),
    onPrimary = Color(0xFF0B0A0A),
    primaryContainer = Color(0xFF3F4D14),
    onPrimaryContainer = Color(0xFFEAFFB4),

    secondary = Color(0xFFE0E0E0),
    onSecondary = Color(0xFF0B0A0A),
    secondaryContainer = Color(0xFF4A4A4A),
    onSecondaryContainer = Color(0xFFEDEDED),

    tertiary = Color(0xFFD4FF3B),
    onTertiary = Color(0xFF0B0A0A),

    background = Color(0xFF0B0A0A),
    onBackground = Color(0xFFE5E5E5),

    surface = Color(0xFF1A1A1A),
    onSurface = Color(0xFFE5E5E5),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB3B3B3),

    error = Color(0xFFFF5A5A), // rojo legible sobre negro (contraste ~6.9:1)
    onError = Color(0xFF690005),

    outline = Color(0xFF3A3A3A),
    outlineVariant = Color(0xFF2A2A2A),
)
