package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.ShapePill
import dev.lsy.vinylscrobbler.ui.theme.ShapeSm
import dev.lsy.vinylscrobbler.ui.theme.Space
import dev.lsy.vinylscrobbler.ui.theme.VsAccent
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsFg
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsMuted
import dev.lsy.vinylscrobbler.ui.theme.VsSurface
import dev.lsy.vinylscrobbler.ui.theme.VsSurfaceWarm

/** Three covers side by side, for the collection and for search hits alike. */
@Composable
fun RecordGrid(content: LazyGridScope.() -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = Space.s6),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
        content = content,
    )
}

@Composable
fun RecordTile(title: String, artist: String, coverUrl: String?, coverStyle: Int, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Column {
            CoverArt(
                coverUrl = coverUrl,
                coverStyle = coverStyle,
                title = title,
                artist = artist,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(ShapeSm),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp, letterSpacing = (-0.01).em, color = VsFg),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = artist,
                style = TextStyle(fontFamily = Inter, fontSize = 11.sp, lineHeight = 14.sp, color = VsMuted),
            )
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
fun RecordGridSkeleton() {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = Space.s4),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ShimmerTile(Modifier.weight(1f).aspectRatio(1f))
                ShimmerTile(Modifier.weight(1f).aspectRatio(1f))
            }
        }
    }
}

/** The small line above the grid: number of records on the left, where they come from on the right. */
@Composable
fun RecordInfoLine(count: String, source: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(count, style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, color = VsMuted))
        if (source != null) Text(source, style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, color = VsMuted))
    }
}

@Composable
fun RecordSearchField(query: String, onQueryChange: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = ShapePill,
        color = VsSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (query.isNotEmpty()) VsAccent else VsBorder),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = Space.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = VsMuted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = tr("Album oder Künstler suchen …", "Search album or artist …"),
                        style = TextStyle(fontFamily = Inter, fontSize = 15.sp, color = VsMuted),
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Inter, fontSize = 15.sp, color = VsFg),
                    cursorBrush = SolidColor(VsAccent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Spacer(Modifier.width(Space.s2))
                Surface(
                    onClick = { onQueryChange("") },
                    shape = CircleShape,
                    color = VsSurfaceWarm,
                    modifier = Modifier.size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = tr("Suche leeren", "Clear search"), tint = VsFg, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun NoRecordsFound(query: String, onSuggestion: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = Space.s5),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(74.dp)
                .border(2.dp, VsBorder, CircleShape)
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = VsMuted, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = tr("Keine Platte für „$query“", "No record for “$query”"),
            style = TextStyle(fontFamily = Inter, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em, color = VsFg),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr("Prüfe die Schreibweise oder such nach einem Künstler.", "Check the spelling or search for an artist."),
            style = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = VsMuted),
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
            listOf("Miles", "Daft Punk", "Joy Division").forEach { suggestion ->
                SuggestionChip(label = suggestion, onClick = { onSuggestion(suggestion) })
            }
        }
    }
}

@Composable
private fun SuggestionChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ShapePill,
        color = VsSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, VsBorder),
    ) {
        Text(
            text = tr("„$label“", "“$label”"),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = TextStyle(fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = VsFg),
        )
    }
}
