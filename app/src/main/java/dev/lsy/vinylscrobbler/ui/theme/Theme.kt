package dev.lsy.vinylscrobbler.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val VinylColorScheme = lightColorScheme(
    primary = VsAccent,
    onPrimary = VsAccentOn,
    primaryContainer = VsSurfaceWarm,
    onPrimaryContainer = VsFg,
    secondary = VsAccent,
    onSecondary = VsAccentOn,
    secondaryContainer = VsSurfaceWarm,
    onSecondaryContainer = VsFg2,
    background = VsBg,
    onBackground = VsFg,
    surface = VsSurface,
    onSurface = VsFg,
    surfaceVariant = VsSurfaceWarm,
    onSurfaceVariant = VsFg2,
    outline = VsBorder,
    outlineVariant = VsBorderSoft,
    error = VsDanger,
    onError = VsSurface,
)

@Composable
fun VinylTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VinylColorScheme,
        typography = VinylTypography,
        shapes = VinylShapes,
        content = content,
    )
}
