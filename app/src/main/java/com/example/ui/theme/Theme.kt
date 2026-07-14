package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color


// Clean Minimalism Color Palette from design specification
val MinimalismBackground = Color(0xFFFDF7FF)
val MinimalismTextPrimary = Color(0xFF1D1B20)
val MinimalismTextSecondary = Color(0xFF49454F)
val MinimalismPrimary = Color(0xFF6750A4)
val MinimalismPrimaryContainer = Color(0xFFEADDFF)
val MinimalismOnPrimaryContainer = Color(0xFF21005D)
val MinimalismSecondaryContainer = Color(0xFFF3EDF7)
val MinimalismOutline = Color(0xFFCAC4D0)
val MinimalismAccent = Color(0xFF6750A4)
val MinimalismWhite = Color(0xFFFFFFFF)

private val CleanMinimalismColorScheme = lightColorScheme(
    primary = MinimalismPrimary,
    onPrimary = Color.White,
    primaryContainer = MinimalismPrimaryContainer,
    onPrimaryContainer = MinimalismOnPrimaryContainer,
    secondary = MinimalismAccent,
    onSecondary = Color.White,
    secondaryContainer = MinimalismSecondaryContainer,
    onSecondaryContainer = MinimalismTextPrimary,
    background = MinimalismBackground,
    onBackground = MinimalismTextPrimary,
    surface = MinimalismWhite,
    onSurface = MinimalismTextPrimary,
    surfaceVariant = MinimalismSecondaryContainer,
    onSurfaceVariant = MinimalismTextSecondary,
    outline = MinimalismOutline
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false, // Force Clean Minimalism theme for consistent presentation
    dynamicColor: Boolean = false, // Force Clean Minimalism color scheme
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CleanMinimalismColorScheme,
        typography = Typography,
        content = content
    )
}

