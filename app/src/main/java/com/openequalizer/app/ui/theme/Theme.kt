package com.openequalizer.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object StudioColors {
    val Background = Color(0xFF0A0D14)
    val Surface = Color(0xFF121826)
    val SurfaceElevated = Color(0xFF1A2234)
    val Border = Color(0xFF243047)
    val Cyan = Color(0xFF00E5FF)
    val Indigo = Color(0xFF818CF8)
    val Emerald = Color(0xFF4ADE80)
    val Amber = Color(0xFFFBBF24)
    val Rose = Color(0xFFF87171)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextMuted = Color(0xFF94A3B8)
}

private val StudioDarkScheme = darkColorScheme(
    primary = StudioColors.Cyan,
    onPrimary = Color(0xFF04131A),
    secondary = StudioColors.Indigo,
    background = StudioColors.Background,
    onBackground = StudioColors.TextPrimary,
    surface = StudioColors.Surface,
    onSurface = StudioColors.TextPrimary,
    surfaceVariant = StudioColors.SurfaceElevated,
    onSurfaceVariant = StudioColors.TextMuted,
    outline = StudioColors.Border
)

@Composable
fun OpenEqualizerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioDarkScheme,
        content = content
    )
}
