package dev.lsy.vinylscrobbler.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.lsy.vinylscrobbler.R

val Inter = FontFamily(
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
    Font(R.font.inter_black, FontWeight.Black),
)

val VsMono = FontFamily.Monospace

val VinylTypography = Typography(
    displayLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, lineHeight = (36 * 1.06).sp, letterSpacing = (-0.025).em),
    displayMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = (30 * 1.06).sp, letterSpacing = (-0.035).em),
    displaySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = 25.sp, lineHeight = (25 * 1.12).sp, letterSpacing = (-0.03).em),
    headlineLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = (24 * 1.12).sp, letterSpacing = (-0.03).em),
    headlineMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, lineHeight = (19 * 1.2).sp, letterSpacing = (-0.02).em),
    titleLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = (17 * 1.2).sp, letterSpacing = (-0.02).em),
    titleMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = (16 * 1.25).sp, letterSpacing = (-0.01).em),
    titleSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = (15 * 1.3).sp, letterSpacing = (-0.01).em),
    bodyLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = (16 * 1.52).sp),
    bodyMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = (14 * 1.52).sp),
    bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = (13 * 1.5).sp),
    labelLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = (15 * 1.0).sp, letterSpacing = (-0.01).em),
    labelMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = (13 * 1.0).sp),
    labelSmall = TextStyle(fontFamily = VsMono, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = (11 * 1.2).sp, letterSpacing = 0.06.em),
)

object VsText {
    val monoMeta = TextStyle(fontFamily = VsMono, fontSize = 11.sp, letterSpacing = 0.06.em, color = VsMuted)
    val eyebrow = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, letterSpacing = 0.18.em, color = VsMuted)
    val microMono = TextStyle(fontFamily = VsMono, fontSize = 10.sp, letterSpacing = 0.08.em, color = VsMuted)
}
