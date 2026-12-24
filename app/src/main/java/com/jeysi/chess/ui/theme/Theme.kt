package com.jeysi.chess.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jeysi.chess.R
import com.jeysi.chess.model.AppThemeMode

val GoogleSansFamily = FontFamily(
    Font(R.font.google_sans_regular, FontWeight.Normal),
    Font(R.font.google_sans_medium, FontWeight.Medium),
    Font(R.font.google_sans_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_bold, FontWeight.Bold)
)

/**
 * Globally disables harsh default ripple/click flashes in favor of smooth spring animations.
 */
object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node() {}
    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = System.identityHashCode(this)
}

/**
 * Explicit hardcoded Light and Dark palettes crafted specifically for each mode
 * instead of relying on generic derived Material defaults.
 */
@Immutable
data class ChessColors(
    val isDark: Boolean,
    val screenBg: Color,
    val cardBg: Color,
    val cardSelectedBg: Color,
    val cardElevatedBg: Color,
    val border: Color,
    val borderSelected: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentBg: Color,
    val accentFg: Color,
    val iconDefault: Color,
    val iconActive: Color,
    val toggleTrackBg: Color,
    val turnDot: Color,
    val turnBadgeBg: Color,
    val turnBadgeText: Color,
    val danger: Color,
    val dangerBg: Color,
    val dangerFg: Color,
    val switchCheckedTrack: Color,
    val switchCheckedThumb: Color,
    val switchUncheckedTrack: Color,
    val switchUncheckedThumb: Color,
    val whitePieceBadgeBg: Color,
    val whitePieceBadgeBorder: Color,
    val blackPieceBadgeBg: Color,
    val blackPieceBadgeBorder: Color
)

val HardcodedDarkColors = ChessColors(
    isDark = true,
    screenBg = Color(0xFF09090B),
    cardBg = Color(0xFF111113),
    cardSelectedBg = Color(0xFF1A1A1F),
    cardElevatedBg = Color(0xFF18181C),
    border = Color(0xFF27272A),
    borderSelected = Color(0xFFFAFAFA),
    divider = Color(0xFF222226),
    textPrimary = Color(0xFFFAFAFA),
    textSecondary = Color(0xFFA1A1AA),
    textMuted = Color(0xFF71717A),
    accentBg = Color(0xFFFAFAFA),
    accentFg = Color(0xFF09090B),
    iconDefault = Color(0xFFA1A1AA),
    iconActive = Color(0xFFFAFAFA),
    toggleTrackBg = Color(0xFF0B0B0E),
    turnDot = Color(0xFF22C55E),
    turnBadgeBg = Color(0xFF16251C),
    turnBadgeText = Color(0xFF86EFAC),
    danger = Color(0xFFE5484D),
    dangerBg = Color(0xFF2B1214),
    dangerFg = Color(0xFFFCA5A5),
    switchCheckedTrack = Color(0xFFFAFAFA),
    switchCheckedThumb = Color(0xFF09090B),
    switchUncheckedTrack = Color(0xFF27272A),
    switchUncheckedThumb = Color(0xFFA1A1AA),
    whitePieceBadgeBg = Color(0xFFFAFAFA),
    whitePieceBadgeBorder = Color(0xFF3F3F46),
    blackPieceBadgeBg = Color(0xFF18181B),
    blackPieceBadgeBorder = Color(0xFF3F3F46)
)

val HardcodedLightColors = ChessColors(
    isDark = false,
    screenBg = Color(0xFFF5F5F7),
    cardBg = Color(0xFFFFFFFF),
    cardSelectedBg = Color(0xFFEBEDF0),
    cardElevatedBg = Color(0xFFF0F1F4),
    border = Color(0xFFDCDFE5),
    borderSelected = Color(0xFF111113),
    divider = Color(0xFFE6E8EC),
    textPrimary = Color(0xFF111113),
    textSecondary = Color(0xFF52525B),
    textMuted = Color(0xFF71717A),
    accentBg = Color(0xFF111113),
    accentFg = Color(0xFFFFFFFF),
    iconDefault = Color(0xFF52525B),
    iconActive = Color(0xFF111113),
    toggleTrackBg = Color(0xFFECEEF2),
    turnDot = Color(0xFF16A34A),
    turnBadgeBg = Color(0xFFDCFCE7),
    turnBadgeText = Color(0xFF15803D),
    danger = Color(0xFFDC2626),
    dangerBg = Color(0xFFFEE2E2),
    dangerFg = Color(0xFF991B1B),
    switchCheckedTrack = Color(0xFF111113),
    switchCheckedThumb = Color(0xFFFFFFFF),
    switchUncheckedTrack = Color(0xFFDCDFE5),
    switchUncheckedThumb = Color(0xFF71717A),
    whitePieceBadgeBg = Color(0xFFFFFFFF),
    whitePieceBadgeBorder = Color(0xFFC4C8D0),
    blackPieceBadgeBg = Color(0xFF18181B),
    blackPieceBadgeBorder = Color(0xFF18181B)
)

val LocalChessColors = staticCompositionLocalOf { HardcodedDarkColors }

object ChessTheme {
    val colors: ChessColors
        @Composable
        get() = LocalChessColors.current
}

private val MonochromeDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFAFAFA),
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF1F1F23),
    onPrimaryContainer = Color(0xFFFAFAFA),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF09090B),
    secondaryContainer = Color(0xFF18181B),
    onSecondaryContainer = Color(0xFFE4E4E7),
    background = Color(0xFF09090B),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF111113),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF1A1A1F),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainerLowest = Color(0xFF09090B),
    surfaceContainerLow = Color(0xFF111113),
    surfaceContainer = Color(0xFF141416),
    surfaceContainerHigh = Color(0xFF1C1C1F),
    surfaceContainerHighest = Color(0xFF242428),
    outline = Color(0xFF27272A),
    outlineVariant = Color(0xFF1E1E22),
    error = Color(0xFFE5484D),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF2B1214),
    onErrorContainer = Color(0xFFFCA5A5)
)

private val MonochromeLightColorScheme = lightColorScheme(
    primary = Color(0xFF111113),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8EAEE),
    onPrimaryContainer = Color(0xFF111113),
    secondary = Color(0xFF52525B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF0F1F4),
    onSecondaryContainer = Color(0xFF18181B),
    background = Color(0xFFF5F5F7),
    onBackground = Color(0xFF111113),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111113),
    surfaceVariant = Color(0xFFEBEDF0),
    onSurfaceVariant = Color(0xFF52525B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFC),
    surfaceContainer = Color(0xFFF5F5F7),
    surfaceContainerHigh = Color(0xFFECEEF2),
    surfaceContainerHighest = Color(0xFFE2E5EA),
    outline = Color(0xFFDCDFE5),
    outlineVariant = Color(0xFFE6E8EC),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B)
)

private val GoogleSansTypography = Typography(
    displayLarge = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.Bold, fontSize = 36.sp, letterSpacing = (-0.6).sp),
    headlineLarge = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, letterSpacing = (-0.1).sp),
    titleMedium = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = GoogleSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.8.sp)
)

@Composable
fun resolveIsDarkTheme(themeMode: AppThemeMode): Boolean = when (themeMode) {
    AppThemeMode.AUTO -> isSystemInDarkTheme()
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
}

@Composable
fun AndroidChessTheme(
    themeMode: AppThemeMode = AppThemeMode.AUTO,
    content: @Composable () -> Unit
) {
    val isDark = resolveIsDarkTheme(themeMode)
    val chessColors = if (isDark) HardcodedDarkColors else HardcodedLightColors
    val colorScheme = if (isDark) MonochromeDarkColorScheme else MonochromeLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GoogleSansTypography
    ) {
        CompositionLocalProvider(
            LocalChessColors provides chessColors,
            LocalIndication provides NoIndication
        ) {
            content()
        }
    }
}
