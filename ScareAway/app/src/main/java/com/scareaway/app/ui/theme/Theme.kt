package com.scareaway.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ScareColors {
    val Background = Color(0xFF080B12) // AMOLED black-blue
    val Surface = Color(0xFF12161F)    // deep charcoal
    val SurfaceHigh = Color(0xFF1B212C)
    val Red = Color(0xFFFF3030)        // emergency red
    val RedDeep = Color(0xFFC81E1E)
    val White = Color(0xFFFFFFFF)
    val Muted = Color(0xFF9AA4B5)
    val Green = Color(0xFF34D27B)
    val Amber = Color(0xFFFFB020)
}

private val ScareColorScheme = darkColorScheme(
    primary = ScareColors.Red,
    onPrimary = ScareColors.White,
    secondary = ScareColors.Red,
    background = ScareColors.Background,
    onBackground = ScareColors.White,
    surface = ScareColors.Surface,
    onSurface = ScareColors.White,
    surfaceVariant = ScareColors.SurfaceHigh,
    onSurfaceVariant = ScareColors.Muted,
    error = ScareColors.Red,
)

@Composable
fun ScareAwayTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ScareColorScheme, content = content)
}
