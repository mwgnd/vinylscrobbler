package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.lsy.vinylscrobbler.data.news.ReleaseNotes
import dev.lsy.vinylscrobbler.i18n.LocalLang
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.ShapeMd
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsFg
import dev.lsy.vinylscrobbler.ui.theme.VsFg2
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsMuted
import dev.lsy.vinylscrobbler.ui.theme.VsSurface

/** What an update brought. [releases] holds more than one when the user skipped a version. */
@Composable
fun WhatsNewDialog(releases: List<ReleaseNotes>, onDismiss: () -> Unit, onOpenSettings: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            shape = ShapeMd,
            color = VsSurface,
            border = BorderStroke(1.dp, VsBorder),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    tr("Was ist neu", "What's new"),
                    modifier = Modifier.semantics { heading() },
                    style = TextStyle(fontFamily = Inter, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em, color = VsFg),
                )
                // Takes what the buttons leave over, so they stay in reach however long the notes are.
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    releases.forEach { Notes(it) }
                }
                Spacer(Modifier.height(20.dp))
                Buttons(onDismiss, onOpenSettings)
            }
        }
    }
}

/** Side by side, or stacked where large text would break a label in the middle of the word. */
@Composable
private fun Buttons(onDismiss: () -> Unit, onOpenSettings: () -> Unit) {
    BoxWithConstraints {
        val labelWidth = (maxWidth - ButtonGap) / 2 - 32.dp
        if (labelWidth >= 100.dp * LocalDensity.current.fontScale) {
            Row(horizontalArrangement = Arrangement.spacedBy(ButtonGap)) {
                VsButton(tr("Einstellungen", "Settings"), onOpenSettings, Modifier.weight(1f))
                VsButton(tr("Alles klar", "Got it"), onDismiss, Modifier.weight(1f), variant = ButtonVariant.Primary)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(ButtonGap)) {
                VsButton(tr("Einstellungen", "Settings"), onOpenSettings)
                VsButton(tr("Alles klar", "Got it"), onDismiss, variant = ButtonVariant.Primary)
            }
        }
    }
}

@Composable
private fun Notes(release: ReleaseNotes) {
    val lang = LocalLang.current
    Spacer(Modifier.height(4.dp))
    Text("Version ${release.versionName}", style = TextStyle(fontFamily = VsMono, fontSize = 11.sp, color = VsMuted))
    release.notes.groupBy { it.kind }.toSortedMap().forEach { (kind, notes) ->
        Spacer(Modifier.height(16.dp))
        Text(
            kind.label(lang).uppercase(),
            style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, letterSpacing = 0.18.em, color = VsMuted),
        )
        notes.forEach { note ->
            Spacer(Modifier.height(6.dp))
            Row {
                Text("•", style = NoteStyle, color = VsMuted)
                Spacer(Modifier.width(8.dp))
                Text(note.text(lang), style = NoteStyle, color = VsFg2)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
}

private val ButtonGap = 10.dp
private val NoteStyle = TextStyle(fontFamily = Inter, fontSize = 14.sp, lineHeight = 20.sp)
