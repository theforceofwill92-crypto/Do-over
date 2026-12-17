package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BroadcastDarkColorScheme = darkColorScheme(
    primary = BroadcastAmber,
    onPrimary = BroadcastBg,
    primaryContainer = BroadcastAmberContainer,
    onPrimaryContainer = BroadcastAmber,
    secondary = BroadcastEmerald,
    onSecondary = BroadcastBg,
    secondaryContainer = BroadcastEmeraldContainer,
    onSecondaryContainer = BroadcastEmerald,
    tertiary = BroadcastSky,
    onTertiary = BroadcastBg,
    background = BroadcastBg,
    onBackground = TextPrimary,
    surface = BroadcastSurface,
    onSurface = TextPrimary,
    surfaceVariant = BroadcastSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BroadcastBorder,
    error = BroadcastRed,
    onError = TextPrimary,
    errorContainer = BroadcastRedContainer,
    onErrorContainer = BroadcastRed
)

@Composable
fun CommishSimTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BroadcastDarkColorScheme,
        typography = Typography,
        content = content
    )
}
