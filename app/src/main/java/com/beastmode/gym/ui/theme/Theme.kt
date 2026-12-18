package com.beastmode.gym.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val BeastDarkColorScheme = darkColorScheme(
    primary = BeastOrange,
    onPrimary = ObsidianBlack,
    primaryContainer = BeastOrangeDark,
    onPrimaryContainer = TextPrimary,
    secondary = BeastAmber,
    onSecondary = ObsidianBlack,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = BeastAmber,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder,
    error = ErrorRed,
    onError = TextPrimary
)

/**
 * Mandatory high-contrast dark theme for Beast Mode.
 */
@Composable
fun BeastModeTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                @Suppress("DEPRECATION")
                window.statusBarColor = ObsidianBlack.toArgb()
                @Suppress("DEPRECATION")
                window.navigationBarColor = SurfaceCard.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = BeastDarkColorScheme,
        typography = BeastModeTypography,
        content = content
    )
}
