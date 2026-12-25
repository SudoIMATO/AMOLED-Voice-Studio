package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AmoledDarkColorScheme = darkColorScheme(
    primary = TextPrimary,
    onPrimary = AmoledBlack,
    secondary = BubblePersonB,
    onSecondary = TextPrimary,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = StudioSheetBg,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = TextMuted,
    outline = StudioBorder,
    error = DangerRed,
    onError = TextPrimary,
)

@Composable
fun AmoledVoiceStudioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AmoledDarkColorScheme,
        typography = StudioTypography,
        content = content,
    )
}
