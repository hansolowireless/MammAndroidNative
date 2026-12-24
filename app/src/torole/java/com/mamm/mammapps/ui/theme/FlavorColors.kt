package com.mamm.mammapps.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

val FlavorColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF0A0A0A),
    primaryContainer = Color(0xFF3A3A3A),
    onPrimaryContainer = Color(0xFFF2F2F2),

    secondary = Color(0xFFE0E0E0),
    onSecondary = Color(0xFF0A0A0A),
    secondaryContainer = Color(0xFF4A4A4A),
    onSecondaryContainer = Color(0xFFEDEDED),

    tertiary = Color(0xFFBDBDBD),
    onTertiary = Color(0xFF0A0A0A),

    background = Color(0xFF000000),
    onBackground = Color(0xFFE5E5E5),

    surface = Color(0xFF1F1F1F),
    onSurface = Color(0xFFE5E5E5),
    surfaceVariant = Color(0xFF2F2F2F),
    onSurfaceVariant = Color(0xFFB3B3B3),

    error = Color(0xFFFF5A5A), // rojo legible sobre negro (contraste ~6.9:1)
    onError = Color(0xFF690005),

    outline = Color(0xFF3A3A3A),
    outlineVariant = Color(0xFF2A2A2A),
)
