package dev.lsy.vinylscrobbler.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lsy.vinylscrobbler.BuildConfig
import dev.lsy.vinylscrobbler.ThemeMode
import dev.lsy.vinylscrobbler.data.Config
import dev.lsy.vinylscrobbler.data.log.ActivityLog
import dev.lsy.vinylscrobbler.i18n.LanguagePref
import dev.lsy.vinylscrobbler.i18n.LocalLang
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.components.ButtonVariant
import dev.lsy.vinylscrobbler.ui.components.LanguagePicker
import dev.lsy.vinylscrobbler.ui.components.PillTone
import dev.lsy.vinylscrobbler.ui.components.ServiceKind
import dev.lsy.vinylscrobbler.ui.components.ServiceMark
import dev.lsy.vinylscrobbler.ui.components.StatePill
import dev.lsy.vinylscrobbler.ui.components.VsButton
import dev.lsy.vinylscrobbler.ui.components.VsIconButton
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.ShapeMd
import dev.lsy.vinylscrobbler.ui.theme.ShapePill
import dev.lsy.vinylscrobbler.ui.theme.Space
import dev.lsy.vinylscrobbler.ui.theme.VsAccent
import dev.lsy.vinylscrobbler.ui.theme.VsAccentOn
import dev.lsy.vinylscrobbler.ui.theme.VsBg
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsBorderSoft
import dev.lsy.vinylscrobbler.ui.theme.VsDanger
import dev.lsy.vinylscrobbler.ui.theme.VsFg
import dev.lsy.vinylscrobbler.ui.theme.VsFg2
import dev.lsy.vinylscrobbler.ui.theme.VsKofi
import dev.lsy.vinylscrobbler.R
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsMuted
import dev.lsy.vinylscrobbler.ui.theme.VsSuccess
import dev.lsy.vinylscrobbler.ui.theme.VsSurface
import dev.lsy.vinylscrobbler.ui.theme.VsSurfaceWarm
import dev.lsy.vinylscrobbler.ui.vsViewModel
import dev.lsy.vinylscrobbler.util.formatBytes
import dev.lsy.vinylscrobbler.util.formatNumber
import dev.lsy.vinylscrobbler.util.formatSyncTime

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenScrobbles: () -> Unit,
    onOpenLog: () -> Unit,
    onResetToStart: () -> Unit,
    viewModel: SettingsViewModel = vsViewModel { locator, _ ->
        SettingsViewModel(locator.settingsRepository, locator.accountsRepository, locator.collectionRepository, locator.scrobbleRepository, locator.authCoordinator, locator.hasStats)
    },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(Unit) {
        viewModel.wiped.collect { onResetToStart() }
    }
    LaunchedEffect(Unit) {
        viewModel.openUrlEvents.collect { url -> uriHandler.openUri(url) }
    }

    Column(Modifier.fillMaxSize()) {
        SettingsAppBar(onBack = onBack)

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Space.s4, end = Space.s4, bottom = Space.s6),
        ) {
            Spacer(Modifier.height(14.dp))
            if (state.demoMode) {
                DemoCard(onExit = viewModel::exitDemo)
                Spacer(Modifier.height(10.dp))
            }
            SupportCard(onDonate = { uriHandler.openUri(Config.KOFI_URL) })

            Eyebrow(tr("KONTEN", "ACCOUNTS"), top = 22.dp)
            DiscogsCard(state = state, onConnect = viewModel::connectDiscogs, onDisconnect = viewModel::disconnectDiscogs, onResync = viewModel::resyncDiscogs)
            Spacer(Modifier.height(10.dp))
            LastFmCard(state = state, onConnect = viewModel::connectLastFm, onDisconnect = viewModel::disconnectLastFm)
            state.accountError?.let { message ->
                Spacer(Modifier.height(10.dp))
                AccountErrorNote(message)
            }
            Spacer(Modifier.height(10.dp))
            ScrobblesEntry(count = state.scrobbleCount, onOpen = onOpenScrobbles)

            Eyebrow(tr("SCROBBLING", "SCROBBLING"), top = 22.dp)
            SettingsCard {
                SwitchRow(tr("Beim Öffnen alle Tracks wählen", "Select all tracks on open"), tr("Trackliste startet mit voller Auswahl", "Tracklist starts fully selected"), state.preselectAll, viewModel::togglePreselectAll, divider = true)
                SwitchRow(tr("Erfolgs-Overlay zeigen", "Show success overlay"), tr("Bestätigung nach jedem Scrobble", "Confirmation after each scrobble"), state.showOverlay, viewModel::toggleShowOverlay, divider = state.anonymousStats != null)
                state.anonymousStats?.let { on ->
                    SwitchRow(tr("Anonyme Statistik", "Anonymous statistics"), tr("Zählt mit, welche Tracks gescrobbelt werden", "Counts which tracks are scrobbled"), on, viewModel::toggleAnonymousStats, divider = false)
                }
            }

            Eyebrow(tr("DARSTELLUNG", "APPEARANCE"), top = 22.dp)
            SettingsCard {
                ThemeModeRow(current = state.themeMode, onPick = viewModel::setThemeMode, divider = true)
                LanguageRow(current = state.languagePref, onPick = viewModel::setLanguagePref, divider = false)
            }

            Eyebrow(tr("APP", "APP"), top = 22.dp)
            SettingsCard {
                LogRow(onOpen = onOpenLog)
                CacheRow(state = state, onClear = viewModel::clearCache)
                ValueRow(tr("Letzter Sync", "Last sync"), null, formatSyncTime(state.lastSyncMillis, LocalLang.current), divider = true)
                ValueRow("Version", null, "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", divider = false)
            }

            Eyebrow(tr("GEFAHRENZONE", "DANGER ZONE"), top = 22.dp)
            DangerCard(state = state, onWipe = viewModel::onWipeTap)

            AppFooter(
                onOpenSource = { uriHandler.openUri(Config.GITHUB_URL) },
                onOpenPrivacy = { uriHandler.openUri(Config.PRIVACY_URL) },
            )
        }
    }
}

@Composable
private fun SettingsAppBar(onBack: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = VsBg.copy(alpha = 0.92f),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = Space.s4, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VsIconButton(onClick = onBack, bordered = false, size = 46.dp, contentDescription = "Zurück") {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = VsFg, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(tr("Einstellungen", "Settings"), style = TextStyle(fontFamily = Inter, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em, color = VsFg))
            Spacer(Modifier.weight(1f))
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                modifier = Modifier.border(1.dp, VsBorder, ShapePill).background(VsSurface, ShapePill).padding(horizontal = 9.dp, vertical = 5.dp),
                style = TextStyle(fontFamily = VsMono, fontSize = 10.sp, color = VsMuted),
            )
        }
    }
}

@Composable
private fun Eyebrow(text: String, top: androidx.compose.ui.unit.Dp) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 2.dp, top = top, bottom = 10.dp),
        style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, letterSpacing = 0.18.em, color = VsMuted),
    )
}

@Composable
private fun SupportCard(onDonate: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeMd,
        color = VsSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, VsKofi.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(Space.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(42.dp).background(VsKofi, androidx.compose.foundation.shape.RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Projekt unterstützen", "Support the project"), style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em, color = VsFg))
                Spacer(Modifier.height(2.dp))
                Text(tr("Kostenlos & werbefrei — ein Kaffee hält die Platten am Drehen.", "Free & ad-free — a coffee keeps the records spinning."), style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, lineHeight = 17.sp, color = VsMuted))
            }
            Spacer(Modifier.width(12.dp))
            Surface(onClick = onDonate, shape = ShapePill, color = VsKofi, modifier = Modifier.height(44.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = Space.s4),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text(tr("Spenden", "Donate"), style = TextStyle(fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White))
                }
            }
        }
    }
}

/**
 * GPL-3.0 asks an interactive program to carry its licence notice; this is where the app does
 * that, next to the source link the licence points at.
 */
@Composable
private fun AppFooter(onOpenSource: () -> Unit, onOpenPrivacy: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = onOpenSource,
            shape = ShapePill,
            color = Color.Transparent,
            border = androidx.compose.foundation.BorderStroke(1.dp, VsBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_github),
                    contentDescription = null,
                    tint = VsFg2,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    tr("Quellcode auf GitHub", "Source on GitHub"),
                    style = TextStyle(fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = VsFg2),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            tr("Freie Software · GPL-3.0", "Free software · GPL-3.0"),
            style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, letterSpacing = 0.08.em, color = VsMuted),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = tr("Datenschutzerklärung", "Privacy policy"),
            modifier = Modifier.clickable(onClick = onOpenPrivacy).padding(horizontal = 8.dp, vertical = 4.dp),
            style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsAccent),
        )
    }
}

@Composable
private fun DemoCard(onExit: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeMd,
        color = VsSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, VsAccent.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(Space.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(42.dp).background(VsAccent, androidx.compose.foundation.shape.RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Demo-Modus aktiv", "Demo mode active"), style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em, color = VsFg))
                Spacer(Modifier.height(2.dp))
                Text(
                    tr(
                        "Beispielsammlung — es wird nichts zu Last.fm gesendet.",
                        "Sample collection — nothing is sent to Last.fm.",
                    ),
                    style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, lineHeight = 17.sp, color = VsMuted),
                )
            }
            Spacer(Modifier.width(12.dp))
            Surface(
                onClick = onExit,
                shape = ShapePill,
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.dp, VsBorder),
                modifier = Modifier.height(44.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Space.s4),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tr("Beenden", "Exit"), style = TextStyle(fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = VsFg))
                }
            }
        }
    }
}

@Composable
private fun ScrobblesEntry(count: Int, onOpen: () -> Unit) {
    SettingsCard {
        Surface(onClick = onOpen, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(34.dp).background(VsSurfaceWarm, androidx.compose.foundation.shape.RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = VsFg2, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Letzte Scrobbles", "Recent Scrobbles"), style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em, color = VsFg))
                    Spacer(Modifier.height(2.dp))
                    Text(tr("Chronologische Historie dieser App", "Chronological history of this app"), style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsMuted))
                }
                Spacer(Modifier.width(12.dp))
                Text("$count", style = TextStyle(fontFamily = VsMono, fontSize = 12.sp, color = VsFg2))
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = VsMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ThemeModeRow(current: ThemeMode, onPick: (ThemeMode) -> Unit, divider: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(tr("Erscheinungsbild", "Appearance"), style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em, color = VsFg))
            Spacer(Modifier.height(2.dp))
            Text(tr("Hell, dunkel oder wie das System", "Light, dark or follow system"), style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsMuted))
        }
        Spacer(Modifier.width(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ThemeMode.entries.forEach { mode ->
                val selected = mode == current
                Surface(
                    onClick = { onPick(mode) },
                    shape = ShapePill,
                    color = if (selected) VsAccent else Color.Transparent,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) VsAccent else VsBorder),
                    modifier = Modifier.height(34.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Text(
                            text = when (mode) {
                                ThemeMode.SYSTEM -> tr("System", "System")
                                ThemeMode.LIGHT -> tr("Hell", "Light")
                                ThemeMode.DARK -> tr("Dunkel", "Dark")
                            },
                            style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = if (selected) VsAccentOn else VsFg2),
                        )
                    }
                }
            }
        }
    }
    if (divider) androidx.compose.material3.HorizontalDivider(color = VsBorderSoft, thickness = 1.dp)
}

@Composable
private fun LanguageRow(current: LanguagePref, onPick: (LanguagePref) -> Unit, divider: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(tr("Sprache", "Language"), style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em, color = VsFg))
            Spacer(Modifier.height(2.dp))
            Text(tr("Deutsch, English oder wie das System", "German, English or follow system"), style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsMuted))
        }
        Spacer(Modifier.width(12.dp))
        LanguagePicker(current = current, onPick = onPick)
    }
    if (divider) androidx.compose.material3.HorizontalDivider(color = VsBorderSoft, thickness = 1.dp)
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeMd,
        color = VsSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, VsBorder),
    ) {
        Column(Modifier.padding(horizontal = Space.s4)) { content() }
    }
}

@Composable
private fun DiscogsCard(state: SettingsUiState, onConnect: () -> Unit, onDisconnect: () -> Unit, onResync: () -> Unit) {
    AccountCard(
        kind = ServiceKind.Discogs,
        name = "Discogs",
        role = discogsRole(state),
        connected = state.discogs != null,
        connecting = state.connectingDiscogs,
        connectLabel = tr("Mit Discogs verbinden", "Connect with Discogs"),
        onConnect = onConnect,
        disconnectLabel = tr("Trennen", "Disconnect"),
        onDisconnect = onDisconnect,
        resyncLabel = tr("Sammlung neu laden", "Reload collection"),
        resyncing = state.resyncingDiscogs,
        onResync = onResync,
    )
}

@Composable
private fun LastFmCard(state: SettingsUiState, onConnect: () -> Unit, onDisconnect: () -> Unit) {
    AccountCard(
        kind = ServiceKind.LastFm,
        name = "Last.fm",
        role = lastFmRole(state),
        connected = state.lastFm != null,
        connecting = state.connectingLastFm,
        connectLabel = tr("Mit Last.fm verbinden", "Connect with Last.fm"),
        onConnect = onConnect,
        disconnectLabel = tr("Trennen", "Disconnect"),
        onDisconnect = onDisconnect,
        resyncLabel = null,
        resyncing = false,
        onResync = null,
    )
}

@Composable
private fun AccountErrorNote(message: String) {
    SettingsCard {
        Text(
            text = message,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsDanger),
        )
    }
}

@Composable
private fun discogsRole(state: SettingsUiState): String = when {
    state.connectingDiscogs -> tr("OAuth-Handshake läuft …", "OAuth handshake in progress …")
    state.discogs != null -> tr("@${state.discogs.username} · ${state.discogs.recordCount} Platten", "@${state.discogs.username} · ${state.discogs.recordCount} records")
    else -> tr("Nicht verbunden", "Not connected")
}

@Composable
private fun lastFmRole(state: SettingsUiState): String = when {
    state.connectingLastFm -> tr("OAuth-Handshake läuft …", "OAuth handshake in progress …")
    state.lastFm != null -> "@${state.lastFm.username} · ${formatNumber(state.scrobbleCount, LocalLang.current)} Vinyl Scrobbles"
    else -> tr("Nicht verbunden", "Not connected")
}

@Composable
private fun AccountCard(
    kind: ServiceKind,
    name: String,
    role: String,
    connected: Boolean,
    connecting: Boolean,
    connectLabel: String,
    onConnect: () -> Unit,
    disconnectLabel: String,
    onDisconnect: () -> Unit,
    resyncLabel: String?,
    resyncing: Boolean,
    onResync: (() -> Unit)?,
) {
    SettingsCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ServiceMark(kind, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = TextStyle(fontFamily = Inter, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em, color = VsFg))
                Spacer(Modifier.height(1.dp))
                Text(role, style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsMuted), maxLines = 1)
            }
            when {
                connected -> StatePill(tr("VERBUNDEN", "CONNECTED"), PillTone.Success)
                connecting -> StatePill(tr("VERBINDE …", "CONNECTING …"), PillTone.Neutral)
                else -> StatePill(tr("GETRENNT", "DISCONNECTED"), PillTone.Neutral)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(Space.s2),
        ) {
            when {
                connecting -> VsButton(tr("Verbinde …", "Connecting …"), onClick = {}, loading = true, enabled = false, minHeight = 44.dp)
                connected -> {
                    if (resyncLabel != null && onResync != null) {
                        VsButton(
                            text = if (resyncing) tr("Lade neu …", "Reloading …") else resyncLabel,
                            onClick = onResync,
                            loading = resyncing,
                            minHeight = 44.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    VsButton(
                        text = disconnectLabel,
                        onClick = onDisconnect,
                        variant = ButtonVariant.Danger,
                        minHeight = 44.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
                else -> VsButton(connectLabel, onClick = onConnect, variant = ButtonVariant.Primary, minHeight = 44.dp)
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onToggle: () -> Unit, divider: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em, color = VsFg))
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsMuted))
        }
        Spacer(Modifier.width(14.dp))
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                uncheckedThumbColor = Color.White,
                checkedTrackColor = VsAccent,
                uncheckedTrackColor = VsSurfaceWarm,
                checkedBorderColor = VsAccent,
                uncheckedBorderColor = VsBorder,
            ),
        )
    }
    if (divider) androidx.compose.material3.HorizontalDivider(color = VsBorderSoft, thickness = 1.dp)
}

@Composable
private fun LogRow(onOpen: () -> Unit) {
    val entries by ActivityLog.entries.collectAsStateWithLifecycle()
    Surface(onClick = onOpen, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(34.dp).background(VsSurfaceWarm, androidx.compose.foundation.shape.RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Article, contentDescription = null, tint = VsFg2, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Protokoll", "Activity log"), style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em, color = VsFg))
                Spacer(Modifier.height(2.dp))
                Text(tr("Ereignisse & Fehler zum Teilen", "Events & errors to share"), style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsMuted))
            }
            Spacer(Modifier.width(12.dp))
            Text("${entries.size}", style = TextStyle(fontFamily = VsMono, fontSize = 12.sp, color = VsFg2))
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = VsMuted, modifier = Modifier.size(18.dp))
        }
    }
    androidx.compose.material3.HorizontalDivider(color = VsBorderSoft, thickness = 1.dp)
}

@Composable
private fun CacheRow(state: SettingsUiState, onClear: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(tr("Cover-Cache", "Cover cache"), style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em, color = VsFg))
            Spacer(Modifier.height(2.dp))
            Text(tr("Bilder deiner Sammlung", "Images of your collection"), style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsMuted))
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = formatBytes(state.cacheBytes, LocalLang.current),
            style = TextStyle(fontFamily = VsMono, fontSize = 12.sp, color = VsFg2),
        )
        Spacer(Modifier.width(Space.s2))
        MiniButton(
            label = when {
                state.clearingCache -> tr("Leere …", "Clearing …")
                state.cacheBytes == 0L -> tr("Bereinigt", "Cleared")
                else -> tr("Leeren", "Clear")
            },
            onClick = onClear,
            enabled = !state.clearingCache,
        )
    }
    androidx.compose.material3.HorizontalDivider(color = VsBorderSoft, thickness = 1.dp)
}

@Composable
private fun ValueRow(title: String, subtitle: String?, value: String, divider: Boolean) {
    Column {
        if (divider) Spacer(Modifier.height(0.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em, color = VsFg))
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsMuted))
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(value, style = TextStyle(fontFamily = VsMono, fontSize = 12.sp, color = VsFg2))
        }
    }
}

@Composable
private fun MiniButton(label: String, onClick: () -> Unit, enabled: Boolean) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ShapePill,
        color = VsSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, VsBorder),
        modifier = Modifier.height(36.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(label, style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = VsFg2))
        }
    }
}

@Composable
private fun DangerCard(state: SettingsUiState, onWipe: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeMd,
        color = VsSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, VsDanger.copy(alpha = 0.30f)),
    ) {
        Column(Modifier.padding(horizontal = Space.s4)) {
            Text(
                tr("Alle Daten zurücksetzen", "Reset all data"),
                modifier = Modifier.padding(top = 14.dp),
                style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = VsDanger),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                tr("Entfernt beide Konten, die Auswahl und alle lokalen Einstellungen von diesem Gerät.", "Removes both accounts, your selection and all local settings from this device."),
                style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, lineHeight = 18.sp, color = VsMuted),
            )
            Spacer(Modifier.height(12.dp))
            VsButton(
                text = if (state.wipeArmed) tr("Wirklich? Tippe erneut", "Sure? Tap again") else tr("Zurücksetzen", "Reset"),
                onClick = onWipe,
                variant = if (state.wipeArmed) ButtonVariant.DangerFilled else ButtonVariant.Danger,
                minHeight = 44.dp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = state.wipedNote.orEmpty(),
                style = TextStyle(fontFamily = VsMono, fontSize = 11.sp, letterSpacing = 0.04.em, color = VsSuccess),
                modifier = Modifier.height(14.dp),
            )
            Spacer(Modifier.height(0.dp))
        }
    }
}
