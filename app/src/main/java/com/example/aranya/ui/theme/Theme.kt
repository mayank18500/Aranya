package com.example.aranya.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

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
    primary = AranyaMintTint,
    onPrimary = AranyaForestGreenDark,
    primaryContainer = AranyaForestGreenLight,
    onPrimaryContainer = AranyaMintTint,
    secondary = AranyaSage,
    onSecondary = AranyaTextInverse,
    background = AranyaForestGreenDark,
    onBackground = AranyaTextInverse,
    surface = AranyaForestGreen,
    onSurface = AranyaTextInverse,
    surfaceVariant = AranyaForestGreenLight,
    onSurfaceVariant = AranyaMintTint,
    outline = AranyaForestGreenLight,
    error = AranyaDanger,
    onError = AranyaTextInverse
)

@Composable
fun AranyaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Aranya is predominantly a warm, nature-tinted light theme based on the Figma design
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
