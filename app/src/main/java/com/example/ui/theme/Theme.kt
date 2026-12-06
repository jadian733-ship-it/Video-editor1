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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class KairoExtendedColors(
    val panelElevated: Color,
    val borderSubtle: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val purpleGlow: Color,
    val icyBlueGlow: Color,
    val heroGradient: Brush,
    val activeTrackGradient: Brush,
)

@Immutable
data class KairoSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val minTouchTarget: Dp = 48.dp,
)

val LocalKairoColors = staticCompositionLocalOf {
    KairoExtendedColors(
        panelElevated = KairoElevatedPanel,
        borderSubtle = KairoSubtleBorder,
        textMuted = KairoTextMuted,
        success = KairoSuccessEmerald,
        warning = KairoWarningAmber,
        error = KairoErrorCoral,
        purpleGlow = KairoElectricPurple,
        icyBlueGlow = KairoIcyBlue,
        heroGradient = Brush.linearGradient(listOf(KairoCharcoalSurface, KairoElectricPurpleContainer)),
        activeTrackGradient = Brush.horizontalGradient(listOf(KairoElectricPurple, KairoIcyBlue)),
    )
}

val LocalKairoSpacing = staticCompositionLocalOf { KairoSpacing() }

private val KairoDarkColorScheme = darkColorScheme(
    primary = KairoElectricPurple,
    onPrimary = KairoTextPrimary,
    primaryContainer = KairoElectricPurpleContainer,
    onPrimaryContainer = KairoOnPurpleContainer,
    secondary = KairoIcyBlue,
    onSecondary = KairoGraphiteBg,
    secondaryContainer = KairoIcyBlueContainer,
    onSecondaryContainer = KairoOnIcyBlueContainer,
    tertiary = KairoFrostedCyan,
    onTertiary = KairoGraphiteBg,
    background = KairoGraphiteBg,
    onBackground = KairoTextPrimary,
    surface = KairoCharcoalSurface,
    onSurface = KairoTextPrimary,
    surfaceVariant = KairoGunmetalContainer,
    onSurfaceVariant = KairoTextSecondary,
    surfaceContainerLowest = KairoGraphiteBg,
    surfaceContainerLow = KairoCharcoalSurface,
    surfaceContainer = KairoGunmetalContainer,
    surfaceContainerHigh = KairoElevatedPanel,
    outline = KairoSubtleBorder,
    outlineVariant = KairoSubtleBorder.copy(alpha = 0.6f),
    error = KairoErrorCoral,
    onError = KairoGraphiteBg,
)

private val KairoLightColorScheme = lightColorScheme(
    primary = KairoPurpleDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = KairoBlueDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = KairoIcyBlue,
    onTertiary = KairoTextInk,
    background = KairoMistBg,
    onBackground = KairoTextInk,
    surface = KairoMistSurface,
    onSurface = KairoTextInk,
    surfaceVariant = KairoMistPanel,
    onSurfaceVariant = KairoTextSlate,
    outline = KairoMistBorder,
    error = Color(0xFFDC2626),
    onError = Color.White,
)

val KairoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun KairoTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KairoDarkColorScheme else KairoLightColorScheme
    val extendedColors = if (darkTheme) {
        KairoExtendedColors(
            panelElevated = KairoElevatedPanel,
            borderSubtle = KairoSubtleBorder,
            textMuted = KairoTextMuted,
            success = KairoSuccessEmerald,
            warning = KairoWarningAmber,
            error = KairoErrorCoral,
            purpleGlow = KairoElectricPurple,
            icyBlueGlow = KairoIcyBlue,
            heroGradient = Brush.linearGradient(
                listOf(KairoCharcoalSurface, KairoElectricPurpleContainer.copy(alpha = 0.72f))
            ),
            activeTrackGradient = Brush.horizontalGradient(listOf(KairoElectricPurple, KairoIcyBlue)),
        )
    } else {
        KairoExtendedColors(
            panelElevated = KairoMistPanel,
            borderSubtle = KairoMistBorder,
            textMuted = KairoTextSlate,
            success = Color(0xFF059669),
            warning = Color(0xFFD97706),
            error = Color(0xFFDC2626),
            purpleGlow = KairoPurpleDeep,
            icyBlueGlow = KairoBlueDeep,
            heroGradient = Brush.linearGradient(
                listOf(KairoMistSurface, Color(0xFFEDE9FE))
            ),
            activeTrackGradient = Brush.horizontalGradient(listOf(KairoPurpleDeep, KairoBlueDeep)),
        )
    }

    CompositionLocalProvider(
        LocalKairoColors provides extendedColors,
        LocalKairoSpacing provides KairoSpacing(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KairoTypography,
            shapes = KairoShapes,
            content = content,
        )
    }
}
