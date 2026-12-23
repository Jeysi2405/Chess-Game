package com.jeysi.chess.ui.theme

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

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7DD3A3),
    onPrimary = Color(0xFF003820),
    primaryContainer = Color(0xFF1D4D37),
    onPrimaryContainer = Color(0xFFD2F5DF),
    secondary = Color(0xFFE0C088),
    onSecondary = Color(0xFF3E2D0D),
    secondaryContainer = Color(0xFF56411E),
    onSecondaryContainer = Color(0xFFFDE6BE),
    background = Color(0xFF111514),
    onBackground = Color(0xFFE6EBE8),
    surface = Color(0xFF171C1B),
    onSurface = Color(0xFFE6EBE8),
    surfaceVariant = Color(0xFF232B29),
    onSurfaceVariant = Color(0xFFBAC4BF),
    outline = Color(0xFF3E4A46)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF266143),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8EED4),
    onPrimaryContainer = Color(0xFF072113),
    secondary = Color(0xFF7B5822),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDEA8),
    onSecondaryContainer = Color(0xFF2A1800),
    background = Color(0xFFF7F8F5),
    onBackground = Color(0xFF181D1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181D1A),
    surfaceVariant = Color(0xFFE8ECE9),
    onSurfaceVariant = Color(0xFF4A544F),
    outline = Color(0xFFC2CBC6)
)

@Composable
fun AndroidChessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
