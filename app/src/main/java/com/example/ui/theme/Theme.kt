package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ForensicSemanticColors(
    val isDark: Boolean,
    val border: Color,
    val borderSubtle: Color,
    val textMuted: Color,
    val groundedBg: Color,
    val groundedBorder: Color,
    val groundedText: Color,
    val partialBg: Color,
    val partialBorder: Color,
    val partialText: Color,
    val abstainedBg: Color,
    val abstainedBorder: Color,
    val abstainedText: Color,
    val answerableAccent: Color,
    val trapAccent: Color,
    val citationAccent: Color,
    val viewerBg: Color,
    val viewerHeaderBg: Color,
    val viewerChunkBand: Color,
    val viewerText: Color,
    val viewerLineNum: Color,
    val viewerHighlightBg: Color,
    val viewerHighlightText: Color
)

private val DarkSemanticColors = ForensicSemanticColors(
    isDark = true,
    border = SlateBorder,
    borderSubtle = SlateBorderSubtle,
    textMuted = TextMutedDark,
    groundedBg = VerdictGroundedBgDark,
    groundedBorder = VerdictGroundedBorderDark,
    groundedText = VerdictGroundedTextDark,
    partialBg = VerdictPartialBgDark,
    partialBorder = VerdictPartialBorderDark,
    partialText = VerdictPartialTextDark,
    abstainedBg = VerdictAbstainedBgDark,
    abstainedBorder = VerdictAbstainedBorderDark,
    abstainedText = VerdictAbstainedTextDark,
    answerableAccent = AnswerableAccentDark,
    trapAccent = TrapAccentDark,
    citationAccent = SignalCyan,
    viewerBg = ViewerBg,
    viewerHeaderBg = ViewerHeaderBg,
    viewerChunkBand = ViewerChunkBand,
    viewerText = ViewerText,
    viewerLineNum = ViewerLineNum,
    viewerHighlightBg = ViewerHighlightBg,
    viewerHighlightText = ViewerHighlightText
)

private val LightSemanticColors = ForensicSemanticColors(
    isDark = false,
    border = LabBorder,
    borderSubtle = LabBorderSubtle,
    textMuted = LabInkMuted,
    groundedBg = VerdictGroundedBgLight,
    groundedBorder = VerdictGroundedBorderLight,
    groundedText = VerdictGroundedTextLight,
    partialBg = VerdictPartialBgLight,
    partialBorder = VerdictPartialBorderLight,
    partialText = VerdictPartialTextLight,
    abstainedBg = VerdictAbstainedBgLight,
    abstainedBorder = VerdictAbstainedBorderLight,
    abstainedText = VerdictAbstainedTextLight,
    answerableAccent = AnswerableAccentLight,
    trapAccent = TrapAccentLight,
    citationAccent = LabBlue,
    viewerBg = ViewerBg,
    viewerHeaderBg = ViewerHeaderBg,
    viewerChunkBand = ViewerChunkBand,
    viewerText = ViewerText,
    viewerLineNum = ViewerLineNum,
    viewerHighlightBg = ViewerHighlightBg,
    viewerHighlightText = ViewerHighlightText
)

val LocalForensicColors = staticCompositionLocalOf { DarkSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = SignalCyan,
    onPrimary = Color(0xFF041C2C),
    primaryContainer = SignalCyanMuted,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = SignalTeal,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = SignalIndigo,
    onTertiary = Color(0xFF1E1B4B),
    background = SlateObsidian,
    onBackground = TextPrimaryDark,
    surface = SlateNavy,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Color(0xFF060A13),
    surfaceContainerLow = SlateNavy,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateSurfaceElevated,
    surfaceContainerHighest = Color(0xFF23324D),
    outline = SlateBorder,
    outlineVariant = SlateBorderSubtle,
    error = VerdictAbstainedBorderDark,
    errorContainer = VerdictAbstainedBgDark,
    onErrorContainer = VerdictAbstainedTextDark
)

private val LightColorScheme = lightColorScheme(
    primary = LabBlue,
    onPrimary = Color.White,
    primaryContainer = LabBlueContainer,
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF0F766E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFF4F46E5),
    onTertiary = Color.White,
    background = LabBackground,
    onBackground = LabInk,
    surface = LabSurface,
    onSurface = LabInk,
    surfaceVariant = LabSurfaceVariant,
    onSurfaceVariant = LabInkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = LabSurface,
    surfaceContainerHigh = Color(0xFFEFF4FA),
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = LabBorder,
    outlineVariant = LabBorderSubtle,
    error = VerdictAbstainedBorderLight,
    errorContainer = VerdictAbstainedBgLight,
    onErrorContainer = VerdictAbstainedTextLight
)

val ForensicShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

object ForensicTheme {
    val colors: ForensicSemanticColors
        @Composable get() = LocalForensicColors.current
}

@Composable
fun AppTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semantic = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalForensicColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ForensicShapes,
            content = content
        )
    }
}
