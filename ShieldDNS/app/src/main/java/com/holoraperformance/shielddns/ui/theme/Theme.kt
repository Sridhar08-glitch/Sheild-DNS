package com.holoraperformance.shielddns.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/**
 * ShieldDNS theme — dark only (v1 has no light theme by design). The system
 * dark-mode flag is ignored; we always apply the dark scheme.
 */
private val DarkColors = darkColorScheme(
    primary = ShieldPrimary,
    onPrimary = ShieldOnPrimary,
    primaryContainer = ShieldPrimaryContainer,
    onPrimaryContainer = ShieldPrimary,
    secondary = ShieldBlue,
    onSecondary = ShieldBlack,
    tertiary = ShieldAmber,
    onTertiary = ShieldBlack,
    error = ShieldRed,
    onError = ShieldBlack,
    background = ShieldBlack,
    onBackground = ShieldOnSurface,
    surface = ShieldSurface,
    onSurface = ShieldOnSurface,
    surfaceVariant = ShieldSurfaceVariant,
    onSurfaceVariant = ShieldOnSurfaceVariant,
    outline = ShieldOutline,
)

@Composable
fun ShieldTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = ShieldTypography,
        content = content,
    )
}
