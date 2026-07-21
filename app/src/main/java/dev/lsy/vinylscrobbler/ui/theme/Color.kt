package dev.lsy.vinylscrobbler.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

internal data class VsPalette(
    val bg: Color,
    val surface: Color,
    val surfaceWarm: Color,
    val fg: Color,
    val fg2: Color,
    val muted: Color,
    val accent: Color,
    val accentOn: Color,
    val accentHover: Color,
    val accentActive: Color,
    val success: Color,
    val warn: Color,
    val danger: Color,
    val border: Color,
    val borderSoft: Color,
    val kofi: Color,
    val kofiOn: Color,
    val discogs: Color,
    val discogsMark: Color,
    val lastFm: Color,
    val lastFmMark: Color,
)

internal val LightPalette = VsPalette(
    bg = Color(0xFFF5F8FF),
    surface = Color(0xFFFFFFFF),
    surfaceWarm = Color(0xFFEAF1FF),
    fg = Color(0xFF101828),
    fg2 = Color(0xFF344054),
    muted = Color(0xFF667085),
    accent = Color(0xFF2563EB),
    accentOn = Color(0xFFFFFFFF),
    accentHover = lerp(Color(0xFF2563EB), Color.Black, 0.08f),
    accentActive = lerp(Color(0xFF2563EB), Color.Black, 0.14f),
    success = Color(0xFF16A34A),
    warn = Color(0xFFF59E0B),
    danger = Color(0xFFEF4444),
    border = Color(0xFFD7E0EF),
    borderSoft = Color(0xFFEDF2F8),
    kofi = Color(0xFFFF5E5B),
    kofiOn = Color(0xFFFFFFFF),
    discogs = Color(0xFF333333),
    discogsMark = Color(0xFF1C1E24),
    lastFm = Color(0xFFD51007),
    lastFmMark = Color(0xFFC4170C),
)

internal val DarkPalette = VsPalette(
    bg = Color(0xFF0E1117),
    surface = Color(0xFF171B22),
    surfaceWarm = Color(0xFF222831),
    fg = Color(0xFFF2F4F8),
    fg2 = Color(0xFFC2C9D6),
    muted = Color(0xFF8A93A3),
    accent = Color(0xFF5B8DEF),
    accentOn = Color(0xFFFFFFFF),
    accentHover = lerp(Color(0xFF5B8DEF), Color.Black, 0.10f),
    accentActive = lerp(Color(0xFF5B8DEF), Color.Black, 0.18f),
    success = Color(0xFF34D058),
    warn = Color(0xFFF0B429),
    danger = Color(0xFFF87171),
    border = Color(0xFF2A313C),
    borderSoft = Color(0xFF212731),
    kofi = Color(0xFFFF6B68),
    kofiOn = Color(0xFFFFFFFF),
    discogs = Color(0xFF333333),
    discogsMark = Color(0xFF2A2D35),
    lastFm = Color(0xFFD51007),
    lastFmMark = Color(0xFFC4170C),
)

internal val LocalVsColors = staticCompositionLocalOf { LightPalette }

val VsBg: Color @Composable get() = LocalVsColors.current.bg
val VsSurface: Color @Composable get() = LocalVsColors.current.surface
val VsSurfaceWarm: Color @Composable get() = LocalVsColors.current.surfaceWarm
val VsFg: Color @Composable get() = LocalVsColors.current.fg
val VsFg2: Color @Composable get() = LocalVsColors.current.fg2
val VsMuted: Color @Composable get() = LocalVsColors.current.muted
val VsAccent: Color @Composable get() = LocalVsColors.current.accent
val VsAccentOn: Color @Composable get() = LocalVsColors.current.accentOn
val VsAccentHover: Color @Composable get() = LocalVsColors.current.accentHover
val VsAccentActive: Color @Composable get() = LocalVsColors.current.accentActive
val VsSuccess: Color @Composable get() = LocalVsColors.current.success
val VsWarn: Color @Composable get() = LocalVsColors.current.warn
val VsDanger: Color @Composable get() = LocalVsColors.current.danger
val VsBorder: Color @Composable get() = LocalVsColors.current.border
val VsBorderSoft: Color @Composable get() = LocalVsColors.current.borderSoft
val VsKofi: Color @Composable get() = LocalVsColors.current.kofi
val VsKofiOn: Color @Composable get() = LocalVsColors.current.kofiOn
val VsDiscogs: Color @Composable get() = LocalVsColors.current.discogs
val VsDiscogsMark: Color @Composable get() = LocalVsColors.current.discogsMark
val VsLastFm: Color @Composable get() = LocalVsColors.current.lastFm
val VsLastFmMark: Color @Composable get() = LocalVsColors.current.lastFmMark
