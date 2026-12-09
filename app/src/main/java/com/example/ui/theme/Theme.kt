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
    val kairoCyan: Color,
    val kairoCyanDeep: Color,
    val homeCyanTile: Color,
    val audioTeal: Color,
    val editorBg: Color,
    val editorSurface: Color,
    val editorPill: Color,
    val editorBorder: Color,
    val navInactive: Color,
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
        panelElevated = KairoEditorElevated,
        borderSubtle = KairoEditorBorder,
        textMuted = KairoTextMuted,
        success = KairoSuccessEmerald,
        warning = KairoWarningAmber,
        error = KairoErrorCoral,
        purpleGlow = KairoElectricPurple,
        icyBlueGlow = KairoCyan,
        kairoCyan = KairoCyan,
        kairoCyanDeep = KairoCyanDeep,
        homeCyanTile = KairoHomeCyanTile,
        audioTeal = KairoAudioTeal,
        editorBg = KairoEditorBg,
        editorSurface = KairoEditorSurface,
        editorPill = KairoEditorPill,
        editorBorder = KairoEditorBorder,
        navInactive = KairoHomeNavMuted,
        heroGradient = Brush.linearGradient(listOf(KairoEditorSurface, KairoElectricPurpleContainer)),
        activeTrackGradient = Brush.horizontalGradient(listOf(KairoCyan, KairoElectricPurple)),
    )
}

val LocalKairoSpacing = staticCompositionLocalOf { KairoSpacing() }

private val KairoDarkColorScheme = darkColorScheme(
    primary = KairoCyan,
    onPrimary = Color(0xFF07090C),
    primaryContainer = KairoElectricPurpleContainer,
    onPrimaryContainer = KairoOnPurpleContainer,
    secondary = KairoCyan,
    onSecondary = Color(0xFF07090C),
    secondaryContainer = KairoIcyBlueContainer,
    onSecondaryContainer = KairoOnIcyBlueContainer,
    tertiary = KairoElectricPurple,
    onTertiary = Color.White,
    background = KairoEditorBg,
    onBackground = KairoTextPrimary,
    surface = KairoEditorSurface,
    onSurface = KairoTextPrimary,
    surfaceVariant = KairoEditorPill,
    onSurfaceVariant = KairoTextSecondary,
    surfaceContainerLowest = KairoEditorBg,
    surfaceContainerLow = KairoEditorSurface,
    surfaceContainer = KairoEditorPill,
    surfaceContainerHigh = KairoEditorElevated,
    outline = KairoEditorBorder,
    outlineVariant = KairoEditorBorder.copy(alpha = 0.6f),
    error = KairoErrorCoral,
    onError = KairoEditorBg,
)

private val KairoLightColorScheme = lightColorScheme(
    primary = KairoHomeInk,
    onPrimary = Color.White,
    primaryContainer = KairoHomeCyanTile,
    onPrimaryContainer = KairoHomeInk,
    secondary = KairoBlueDeep,
    onSecondary = Color.White,
    secondaryContainer = KairoHomeCyanTile,
    onSecondaryContainer = KairoHomeInk,
    tertiary = KairoPurpleDeep,
    onTertiary = Color.White,
    background = KairoHomeBg,
    onBackground = KairoHomeInk,
    surface = KairoHomeSurface,
    onSurface = KairoHomeInk,
    surfaceVariant = KairoHomeCardSubtle,
    onSurfaceVariant = KairoHomeSlate,
    surfaceContainerLowest = KairoHomeBg,
    surfaceContainerLow = KairoHomeBg,
    surfaceContainer = KairoHomeCardSubtle,
    surfaceContainerHigh = KairoHomeCyanTile,
    outline = KairoHomeBorder,
    outlineVariant = KairoHomeBorder,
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
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KairoDarkColorScheme else KairoLightColorScheme
    val extendedColors = if (darkTheme) {
        KairoExtendedColors(
            panelElevated = KairoEditorElevated,
            borderSubtle = KairoEditorBorder,
            textMuted = KairoTextMuted,
            success = KairoSuccessEmerald,
            warning = KairoWarningAmber,
            error = KairoErrorCoral,
            purpleGlow = KairoElectricPurple,
            icyBlueGlow = KairoCyan,
            kairoCyan = KairoCyan,
            kairoCyanDeep = KairoCyanDeep,
            homeCyanTile = KairoHomeCyanTile,
            audioTeal = KairoAudioTeal,
            editorBg = KairoEditorBg,
            editorSurface = KairoEditorSurface,
            editorPill = KairoEditorPill,
            editorBorder = KairoEditorBorder,
            navInactive = KairoTextMuted,
            heroGradient = Brush.linearGradient(
                listOf(KairoEditorSurface, KairoElectricPurpleContainer.copy(alpha = 0.72f)),
            ),
            activeTrackGradient = Brush.horizontalGradient(listOf(KairoCyan, KairoElectricPurple)),
        )
    } else {
        KairoExtendedColors(
            panelElevated = KairoHomeCardSubtle,
            borderSubtle = KairoHomeBorder,
            textMuted = KairoHomeSlate,
            success = Color(0xFF059669),
            warning = Color(0xFFD97706),
            error = Color(0xFFDC2626),
            purpleGlow = KairoPurpleDeep,
            icyBlueGlow = KairoBlueDeep,
            kairoCyan = KairoCyan,
            kairoCyanDeep = KairoCyanDeep,
            homeCyanTile = KairoHomeCyanTile,
            audioTeal = KairoAudioTeal,
            editorBg = KairoEditorBg,
            editorSurface = KairoEditorSurface,
            editorPill = KairoEditorPill,
            editorBorder = KairoEditorBorder,
            navInactive = KairoHomeNavMuted,
            heroGradient = Brush.linearGradient(
                listOf(Color(0xFF0A1229), Color(0xFF1A103D), Color(0xFF093A52)),
            ),
            activeTrackGradient = Brush.horizontalGradient(listOf(KairoBlueDeep, KairoPurpleDeep)),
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
