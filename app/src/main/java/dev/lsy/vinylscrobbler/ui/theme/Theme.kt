package dev.lsy.vinylscrobbler.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import dev.lsy.vinylscrobbler.ThemeMode

private fun buildScheme(p: VsPalette, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = p.accent,
        onPrimary = p.accentOn,
        primaryContainer = p.surfaceWarm,
        onPrimaryContainer = p.fg,
        secondary = p.accent,
        onSecondary = p.accentOn,
        secondaryContainer = p.surfaceWarm,
        onSecondaryContainer = p.fg2,
        background = p.bg,
        onBackground = p.fg,
        surface = p.surface,
        onSurface = p.fg,
        surfaceVariant = p.surfaceWarm,
        onSurfaceVariant = p.fg2,
        outline = p.border,
        outlineVariant = p.borderSoft,
        error = p.danger,
        onError = p.surface,
    )
}

@Composable
fun VinylTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val palette = if (dark) DarkPalette else LightPalette

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(LocalVsColors provides palette) {
        MaterialTheme(
            colorScheme = buildScheme(palette, dark),
            typography = VinylTypography,
            shapes = VinylShapes,
            content = content,
        )
    }
}
