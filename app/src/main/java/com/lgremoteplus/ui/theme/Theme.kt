package com.lgremoteplus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AmoledDarkColorScheme = darkColorScheme(
    primary = AccentCrimson,
    onPrimary = TextPrimary,
    primaryContainer = AccentCrimsonSoft,
    onPrimaryContainer = AccentRose,
    secondary = SurfaceElevated,
    onSecondary = TextPrimary,
    secondaryContainer = SurfaceControl,
    onSecondaryContainer = TextPrimary,
    tertiary = StatusConnected,
    onTertiary = AmoledBlack,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = SurfaceObsidian,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = StatusError,
    onError = TextPrimary,
    errorContainer = StatusErrorSoft,
    onErrorContainer = AccentRose
)

@Composable
fun LGRemotePlusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AmoledDarkColorScheme,
        typography = LGRemoteTypography,
        content = content
    )
}
