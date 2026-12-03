package com.example.video.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CapCutDarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    secondary = CyanBadge,
    background = DarkBg,
    surface = DarkSurface,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun VideoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CapCutDarkColorScheme,
        typography = Typography,
        content = content
    )
}
