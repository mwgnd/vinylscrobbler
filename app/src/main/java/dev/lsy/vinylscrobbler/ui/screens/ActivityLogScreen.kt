package dev.lsy.vinylscrobbler.ui.screens

import android.content.Intent
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lsy.vinylscrobbler.data.log.ActivityLog
import dev.lsy.vinylscrobbler.data.log.LogEntry
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.components.CountChip
import dev.lsy.vinylscrobbler.ui.components.VsIconButton
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.Space
import dev.lsy.vinylscrobbler.ui.theme.VsBg
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsDanger
import dev.lsy.vinylscrobbler.ui.theme.VsFg
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsMuted

@Composable
fun ActivityLogScreen(onBack: () -> Unit) {
    val entries by ActivityLog.entries.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val shareTitle = tr("Protokoll teilen", "Share log")

    Column(Modifier.fillMaxSize()) {
        Surface(modifier = Modifier.fillMaxWidth(), color = VsBg.copy(alpha = 0.92f)) {
            Row(
                modifier = Modifier.padding(start = 6.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VsIconButton(onClick = onBack, bordered = false, size = 46.dp, contentDescription = tr("Zurück", "Back")) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = VsFg, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr("Protokoll", "Activity log"),
                    style = TextStyle(fontFamily = Inter, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em, color = VsFg),
                )
                Spacer(Modifier.width(8.dp))
                CountChip("${entries.size}")
                Spacer(Modifier.weight(1f))
                VsIconButton(
                    onClick = { clipboard.setText(AnnotatedString(ActivityLog.snapshotText())) },
                    enabled = entries.isNotEmpty(),
                    contentDescription = tr("Kopieren", "Copy"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(2.dp))
                VsIconButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "VinylScrobbler log")
                            putExtra(Intent.EXTRA_TEXT, ActivityLog.snapshotText())
                        }
                        context.startActivity(Intent.createChooser(intent, shareTitle))
                    },
                    enabled = entries.isNotEmpty(),
                    contentDescription = tr("Teilen", "Share"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(2.dp))
                VsIconButton(
                    onClick = ActivityLog::clear,
                    enabled = entries.isNotEmpty(),
                    contentDescription = tr("Leeren", "Clear"),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (entries.isEmpty()) {
            LogEmpty()
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(entries.asReversed(), key = { it.id }) { entry ->
                    LogRow(entry)
                }
            }
        }
    }
}

@Composable
private fun LogRow(entry: LogEntry) {
    val accent = if (entry.level == LogEntry.Level.ERROR) VsDanger else VsMuted
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.s4, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = timeOnly(entry.timeMillis),
            style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, color = VsMuted),
            modifier = Modifier.width(58.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.tag,
                style = TextStyle(fontFamily = VsMono, fontSize = 10.sp, letterSpacing = 0.12.em, color = accent),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = entry.message,
                style = TextStyle(fontFamily = Inter, fontSize = 13.sp, lineHeight = 18.sp, color = VsFg),
            )
        }
    }
}

@Composable
private fun LogEmpty() {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = Space.s5),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(74.dp).border(2.dp, VsBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Article, contentDescription = null, tint = VsMuted, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = tr("Noch keine Einträge", "No entries yet"),
            style = TextStyle(fontFamily = Inter, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em, color = VsFg),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr("Hier erscheinen Verbindungs-, Sync- und Scrobble-Ereignisse.", "Connection, sync and scrobble events show up here."),
            style = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = VsMuted),
        )
    }
}

private fun timeOnly(millis: Long): String =
    java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date(millis))
