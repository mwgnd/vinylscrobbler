package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.RadiusSm
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsSurfaceWarm

private data class CoverSpec(val colors: List<Color>, val onColor: Color)

private val COVER_SPECS = listOf(
    CoverSpec(listOf(Color(0xFF0E2F6E), Color(0xFF1A4AA0), Color(0xFF081C44)), Color(0xFFF2F7FF)),
    CoverSpec(listOf(Color(0xFFFF6A1F), Color(0xFFB81F0A), Color(0xFF170C08)), Color(0xFFFFF6EC)),
    CoverSpec(listOf(Color(0xFF0D2418), Color(0xFF123524), Color(0xFF0A1C12)), Color(0xFFE8F7EC)),
    CoverSpec(listOf(Color(0xFF2A0F3D), Color(0xFF6D1D5F), Color(0xFFC2466B)), Color(0xFFFFEEF6)),
    CoverSpec(listOf(Color(0xFFEEC84A), Color(0xFFE2B737)), Color(0xFF141414)),
    CoverSpec(listOf(Color(0xFF101623), Color(0xFF05070D)), Color(0xFFC9D4E6)),
    CoverSpec(listOf(Color(0xFFF4F1E8), Color(0xFFE7E2D3)), Color(0xFF141414)),
    CoverSpec(listOf(Color(0xFFB48BD8), Color(0xFF7F74C9)), Color.White),
    CoverSpec(listOf(Color(0xFF0E1116), Color(0xFF181D25)), Color(0xFFF2F4F8)),
    CoverSpec(listOf(Color(0xFF0B0B0D), Color(0xFF1B1B1F)), Color(0xFFF5F5F2)),
    CoverSpec(listOf(Color(0xFF06343B), Color(0xFF0B5E63), Color(0xFF031E22)), Color(0xFFD9F4F1)),
    CoverSpec(listOf(Color(0xFFA3132F), Color(0xFF170609)), Color(0xFFFFEEF1)),
    CoverSpec(listOf(Color(0xFFDFE3CD), Color(0xFFD0D6BA)), Color(0xFF1C2210)),
    CoverSpec(listOf(Color(0xFF160B2C), Color(0xFF251345)), Color(0xFFE7D9FF)),
    CoverSpec(listOf(Color(0xFFDCEBFF), Color(0xFF8FB4EA)), Color(0xFF0C2444)),
    CoverSpec(listOf(Color(0xFF17181D), Color(0xFF24252C)), Color(0xFFF3EFE2)),
)

private fun coverSpec(style: Int): CoverSpec =
    COVER_SPECS.getOrElse((style - 1).coerceIn(0, COVER_SPECS.lastIndex)) { COVER_SPECS[0] }

@Composable
fun CoverArt(
    coverUrl: String?,
    coverStyle: Int,
    title: String,
    artist: String,
    modifier: Modifier = Modifier,
) {
    if (coverUrl != null) {
        AsyncImage(
            model = coverUrl,
            contentDescription = "$title von $artist",
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        DemoCover(coverStyle = coverStyle, title = title, artist = artist, modifier = modifier)
    }
}

@Composable
fun DemoCover(coverStyle: Int, title: String, artist: String, modifier: Modifier = Modifier) {
    val spec = coverSpec(coverStyle)
    Box(modifier = modifier.background(Brush.linearGradient(spec.colors))) {
        Text(
            text = artist.uppercase(),
            modifier = Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 7.dp, end = 8.dp),
            style = TextStyle(fontFamily = VsMono, fontSize = 7.sp, letterSpacing = 0.14.em, color = spec.onColor.copy(alpha = 0.85f)),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = title.uppercase(),
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 8.dp, end = 6.dp, bottom = 7.dp),
            style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, lineHeight = 17.sp, letterSpacing = (-0.02).em, color = spec.onColor),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MiniCover(coverUrl: String?, coverStyle: Int, title: String, modifier: Modifier = Modifier) {
    if (coverUrl != null) {
        AsyncImage(
            model = coverUrl,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        val spec = coverSpec(coverStyle)
        Box(modifier = modifier.background(Brush.linearGradient(spec.colors)), contentAlignment = Alignment.Center) {
            Text(
                text = title.uppercase(),
                modifier = Modifier.padding(4.dp),
                style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp, lineHeight = 9.sp, letterSpacing = (-0.02).em, color = spec.onColor),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ShimmerTile(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1100, easing = LinearEasing)),
        label = "shimmer-progress",
    )
    Box(modifier = modifier.clip(RoundedCornerShape(RadiusSm)).background(VsSurfaceWarm)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val band = w * 0.55f
            val start = progress * (w + band) - band
            val skew = h * 0.35f
            val path = Path().apply {
                moveTo(start, 0f)
                lineTo(start + band, 0f)
                lineTo(start + band - skew, h)
                lineTo(start - skew, h)
                close()
            }
            drawPath(path, Color.White.copy(alpha = 0.65f))
        }
    }
}
