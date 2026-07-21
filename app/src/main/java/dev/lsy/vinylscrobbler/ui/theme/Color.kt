package dev.lsy.vinylscrobbler.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

val VsBg = Color(0xFFF5F8FF)
val VsSurface = Color(0xFFFFFFFF)
val VsSurfaceWarm = Color(0xFFEAF1FF)

val VsFg = Color(0xFF101828)
val VsFg2 = Color(0xFF344054)
val VsMuted = Color(0xFF667085)

val VsAccent = Color(0xFF2563EB)
val VsAccentOn = Color(0xFFFFFFFF)
val VsAccentHover = lerp(VsAccent, Color.Black, 0.08f)
val VsAccentActive = lerp(VsAccent, Color.Black, 0.14f)

val VsSuccess = Color(0xFF16A34A)
val VsWarn = Color(0xFFF59E0B)
val VsDanger = Color(0xFFEF4444)

val VsBorder = Color(0xFFD7E0EF)
val VsBorderSoft = Color(0xFFEDF2F8)

val VsKofi = Color(0xFFFF5E5B)
val VsKofiOn = Color(0xFFFFFFFF)

val VsDiscogs = Color(0xFF333333)
val VsDiscogsMark = Color(0xFF1C1E24)
val VsLastFm = Color(0xFFD51007)
val VsLastFmMark = Color(0xFFC4170C)
