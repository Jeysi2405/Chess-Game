package com.jeysi.chess.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFFEBE7DE),
    onPrimary = Color(0xFF161512),
    primaryContainer = Color(0xFF2D2B26),
    onPrimaryContainer = Color(0xFFECEAE4),
    secondary = Color(0xFFB5B0A5),
    onSecondary = Color(0xFF161512),
    secondaryContainer = Color(0xFF272520),
    onSecondaryContainer = Color(0xFFE5E2DA),
    background = Color(0xFF161512),
    onBackground = Color(0xFFECEAE4),
    surface = Color(0xFF1E1D1A),
    onSurface = Color(0xFFECEAE4),
    surfaceVariant = Color(0xFF282622),
    onSurfaceVariant = Color(0xFF9C988F),
    surfaceContainerLow = Color(0xFF1C1B18),
    surfaceContainer = Color(0xFF21201C),
    surfaceContainerHigh = Color(0xFF282622),
    outline = Color(0xFF3A3832),
    outlineVariant = Color(0xFF2B2924),
    error = Color(0xFFD94A4A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF3A1D1D),
    onErrorContainer = Color(0xFFF5C2C2)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF1A1916),
    onPrimary = Color(0xFFFAF9F6),
    primaryContainer = Color(0xFFE8E5DD),
    onPrimaryContainer = Color(0xFF1A1916),
    secondary = Color(0xFF5A574F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECE9E2),
    onSecondaryContainer = Color(0xFF24221E),
    background = Color(0xFFF6F5F1),
    onBackground = Color(0xFF1A1916),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1916),
    surfaceVariant = Color(0xFFECEAE3),
    onSurfaceVariant = Color(0xFF6B6860),
    surfaceContainerLow = Color(0xFFFAF9F6),
    surfaceContainer = Color(0xFFF3F1EB),
    surfaceContainerHigh = Color(0xFFECEAE3),
    outline = Color(0xFFD4D0C7),
    outlineVariant = Color(0xFFE6E3DB),
    error = Color(0xFFC93B3B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFBE7E7),
    onErrorContainer = Color(0xFF691A1A)
)

@Composable
fun AndroidChessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
