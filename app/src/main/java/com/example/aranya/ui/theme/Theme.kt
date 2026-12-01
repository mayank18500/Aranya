package com.example.aranya.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class AranyaExtendedColors(
    val brandGreen: Color,
    val headingGreen: Color,
    val safetyHeroBg: Color,
    val sage: Color,
    val mintTint: Color,
    val mintTintLight: Color,
    val divider: Color,
    val textMuted: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val emergencyCardBg: Color,
    val danger: Color,
    val dangerBg: Color
)

private val LightExtendedColors = AranyaExtendedColors(
    brandGreen = AranyaForestGreen,
    headingGreen = AranyaForestGreenDark,
    safetyHeroBg = AranyaForestGreenDark,
    sage = AranyaSage,
    mintTint = AranyaMintTint,
    mintTintLight = AranyaMintTintLight,
    divider = AranyaDivider,
    textMuted = AranyaTextMuted,
    success = AranyaSuccess,
    successBg = AranyaSuccessBg,
    warning = AranyaWarning,
    warningBg = AranyaWarningBg,
    emergencyCardBg = AranyaEmergencyCardBg,
    danger = AranyaDanger,
    dangerBg = AranyaDangerBg
)

private val DarkExtendedColors = AranyaExtendedColors(
    brandGreen = AranyaDarkBrandFill,
    headingGreen = AranyaDarkTextPrimary,
    safetyHeroBg = AranyaDarkSafetyHero,
    sage = AranyaDarkSage,
    mintTint = AranyaDarkPrimaryContainer,
    mintTintLight = AranyaDarkSurfaceElevated,
    divider = AranyaDarkDivider,
    textMuted = AranyaDarkTextMuted,
    success = AranyaDarkSuccess,
    successBg = AranyaDarkSuccessBg,
    warning = AranyaDarkWarning,
    warningBg = AranyaDarkWarningBg,
    emergencyCardBg = AranyaDarkEmergencyCardBg,
    danger = AranyaDarkDanger,
    dangerBg = AranyaDarkDangerBg
)

val LocalAranyaColors = staticCompositionLocalOf { LightExtendedColors }

val MaterialTheme.aranyaColors: AranyaExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAranyaColors.current

private val LightColorScheme = lightColorScheme(
    primary = AranyaForestGreen,
    onPrimary = AranyaTextInverse,
    primaryContainer = AranyaMintTint,
    onPrimaryContainer = AranyaForestGreenDark,
    secondary = AranyaSage,
    onSecondary = AranyaTextInverse,
    background = AranyaBackground,
    onBackground = AranyaTextPrimary,
    surface = AranyaSurface,
    onSurface = AranyaTextPrimary,
    surfaceVariant = AranyaMintTintLight,
    onSurfaceVariant = AranyaTextSecondary,
    outline = AranyaCardBorder,
    error = AranyaDanger,
    onError = AranyaTextInverse
)

private val DarkColorScheme = darkColorScheme(
    primary = AranyaDarkPrimary,
    onPrimary = AranyaDarkOnPrimary,
    primaryContainer = AranyaDarkPrimaryContainer,
    onPrimaryContainer = AranyaDarkOnPrimaryContainer,
    secondary = AranyaDarkSage,
    onSecondary = AranyaDarkOnPrimary,
    background = AranyaDarkBackground,
    onBackground = AranyaDarkTextPrimary,
    surface = AranyaDarkSurface,
    onSurface = AranyaDarkTextPrimary,
    surfaceVariant = AranyaDarkSurfaceElevated,
    onSurfaceVariant = AranyaDarkTextSecondary,
    outline = AranyaDarkCardBorder,
    error = AranyaDarkDanger,
    onError = Color(0xFF2B0B0E)
)

@Composable
fun AranyaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalAranyaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
