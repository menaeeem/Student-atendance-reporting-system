package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = SchoolGreenLight,
    onPrimary = SchoolGreenDark,
    primaryContainer = SchoolGreenDark,
    onPrimaryContainer = SchoolGreenLight,
    secondary = SchoolGoldLight,
    onSecondary = Color.Black,
    secondaryContainer = SchoolGoldDark,
    onSecondaryContainer = SchoolGoldLight,
    background = SchoolBgDark,
    surface = SchoolSurfaceDark,
    onBackground = Color(0xFFE2EBE4),
    onSurface = Color(0xFFE2EBE4),
    surfaceVariant = SchoolSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFB5C4B9),
    error = StatusAbsentColor
)

private val LightColorScheme = lightColorScheme(
    primary = SchoolGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = SchoolGreenLight,
    onPrimaryContainer = SchoolGreenDark,
    secondary = SchoolGold,
    onSecondary = Color.White,
    secondaryContainer = SchoolGoldLight,
    onSecondaryContainer = SchoolGoldDark,
    background = SchoolBgLight,
    surface = SchoolSurfaceLight,
    onBackground = Color(0xFF111827),
    onSurface = Color(0xFF111827),
    surfaceVariant = SchoolSurfaceVariantLight,
    onSurfaceVariant = Color(0xFF374151),
    outline = SchoolBorderLight,
    error = StatusAbsentColor
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false, // Always keep clear, bright light theme as requested
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
