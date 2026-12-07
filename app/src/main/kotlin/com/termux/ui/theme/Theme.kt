package com.termux.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AgentColorScheme = darkColorScheme(
    primary = Tokens.accent,
    onPrimary = Tokens.onAccent,
    background = Tokens.canvas,
    onBackground = Tokens.textPrimary,
    surface = Tokens.surface,
    onSurface = Tokens.textPrimary,
    surfaceVariant = Tokens.elevated,
    onSurfaceVariant = Tokens.textSecondary,
    outline = Tokens.hairline,
    error = Tokens.statusDead,
    onError = Tokens.onAccent
)

private val MaterialTypography = Typography(
    titleMedium = AgentTypography.title,
    bodyMedium = AgentTypography.body,
    labelMedium = AgentTypography.label,
    labelSmall = AgentTypography.caption
)

@Composable
fun AgentTermTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AgentColorScheme,
        typography = MaterialTypography,
        content = content
    )
}
