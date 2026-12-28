package dev.lsy.vinylscrobbler.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lsy.vinylscrobbler.data.Config
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.components.ButtonVariant
import dev.lsy.vinylscrobbler.ui.components.LanguagePicker
import dev.lsy.vinylscrobbler.ui.components.ServiceKind
import dev.lsy.vinylscrobbler.ui.components.ServiceMark
import dev.lsy.vinylscrobbler.ui.components.VinylDisc
import dev.lsy.vinylscrobbler.ui.components.VsButton
import dev.lsy.vinylscrobbler.ui.components.VsIconButton
import dev.lsy.vinylscrobbler.ui.components.dashedBorder
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.RadiusMd
import dev.lsy.vinylscrobbler.ui.theme.RadiusSm
import dev.lsy.vinylscrobbler.ui.theme.ShapeMd
import dev.lsy.vinylscrobbler.ui.theme.ShapePill
import dev.lsy.vinylscrobbler.ui.theme.ShapeSm
import dev.lsy.vinylscrobbler.ui.theme.Space
import dev.lsy.vinylscrobbler.ui.theme.VsAccent
import dev.lsy.vinylscrobbler.ui.theme.VsBg
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsFg
import dev.lsy.vinylscrobbler.ui.theme.VsFg2
import dev.lsy.vinylscrobbler.ui.theme.VsKofi
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsMuted
import dev.lsy.vinylscrobbler.ui.theme.VsSurface
import dev.lsy.vinylscrobbler.ui.theme.VsSuccess
import dev.lsy.vinylscrobbler.ui.theme.VsDanger
import dev.lsy.vinylscrobbler.ui.vsViewModel

@Composable
fun ConnectScreen(
    onConnected: () -> Unit,
    onContinueToSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ConnectViewModel = vsViewModel { locator, _ ->
        ConnectViewModel(locator.accountsRepository, locator.collectionRepository, locator.authCoordinator, locator.settingsRepository)
    },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.openUrlEvents.collect { url -> uriHandler.openUri(url) }
    }

    Column(Modifier.fillMaxSize()) {
        ConnectAppBar(
            languagePref = state.languagePref,
            onPickLanguage = viewModel::setLanguagePref,
            onOpenSettings = onOpenSettings,
        )

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Space.s5),
        ) {
            Spacer(Modifier.height(10.dp))
            Hero()
            Spacer(Modifier.height(22.dp))

            ConnectAccountCard(
                kind = ServiceKind.Discogs,
                name = "Discogs",
                role = tr("Sammlung & Cover laden", "Collection & covers"),
                state = state.discogs,
                connectLabel = tr("Mit Discogs verbinden", "Connect with Discogs"),
                connectingLabel = tr("Autorisiere via OAuth …", "Authorizing via OAuth …"),
                onConnect = viewModel::connectDiscogs,
                onCancel = viewModel::cancelDiscogs,
                withoutAccount = state.withoutDiscogs,
                onUseWithoutAccount = viewModel::useWithoutDiscogs,
            )
            Spacer(Modifier.height(14.dp))
            ConnectAccountCard(
                kind = ServiceKind.LastFm,
                name = "Last.fm",
                role = tr("Scrobbles senden", "Send scrobbles"),
                state = state.lastFm,
                connectLabel = tr("Mit Last.fm verbinden", "Connect with Last.fm"),
                connectingLabel = tr("Handshake mit Last.fm …", "Handshake with Last.fm …"),
                onConnect = viewModel::connectLastFm,
                onCancel = viewModel::cancelLastFm,
            )
            Spacer(Modifier.height(14.dp))

            KofiLink(onClick = { uriHandler.openUri(Config.KOFI_URL) })
            Spacer(Modifier.height(Space.s5))
        }

        ConnectActionBar(
            state = state,
            onContinue = {
                if (state.toSearch) viewModel.continueToSearch(onContinueToSearch) else viewModel.continueToCollection(onConnected)
            },
            onStartDemo = { viewModel.startDemo(onConnected) },
        )
    }
}

@Composable
private fun ConnectAppBar(
    languagePref: dev.lsy.vinylscrobbler.i18n.LanguagePref,
    onPickLanguage: (dev.lsy.vinylscrobbler.i18n.LanguagePref) -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = Space.s5, end = Space.s5, top = 14.dp, bottom = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WordmarkDot()
            Spacer(Modifier.width(10.dp))
            Text(
                text = "VinylScrobbler",
                style = TextStyle(fontFamily = Inter, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em, color = VsFg),
            )
            Spacer(Modifier.weight(1f))
            VsIconButton(onClick = onOpenSettings, contentDescription = "Einstellungen öffnen") {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tr("SPRACHE", "LANGUAGE"),
                style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, letterSpacing = 0.18.em, color = VsMuted),
            )
            LanguagePicker(current = languagePref, onPick = onPickLanguage)
        }
    }
}

@Composable
private fun WordmarkDot(modifier: Modifier = Modifier) {
    val accent = VsAccent
    val bg = VsBg
    Canvas(modifier.size(22.dp)) {
        val r = size.minDimension / 2f
        val c = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        drawCircle(Color(0xFF171A20), radius = r, center = c)
        drawCircle(Color(0xFF242833), radius = r * 0.7f, center = c)
        drawCircle(Color(0xFF171A20), radius = r * 0.45f, center = c)
        drawCircle(accent, radius = r * 0.26f, center = c)
        drawCircle(bg, radius = r * 0.08f, center = c)
    }
}

@Composable
private fun Hero() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        VinylDisc(modifier = Modifier.size(116.dp))
        Spacer(Modifier.width(18.dp))
        Column {
            Text(
                text = tr("Verbinde deine Quellen", "Connect your sources"),
                style = MaterialTheme.typography.displaySmall,
                color = VsFg,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr(
                    "Last.fm zählt deine Plays. Discogs liefert deine Sammlung, ist aber kein Muss.",
                    "Last.fm counts your plays. Discogs brings your collection, but it's optional.",
                ),
                style = TextStyle(fontFamily = Inter, fontSize = 13.5.sp, lineHeight = 20.sp, color = VsMuted),
            )
        }
    }
}

@Composable
private fun ConnectAccountCard(
    kind: ServiceKind,
    name: String,
    role: String,
    state: AccountUiState,
    connectLabel: String,
    connectingLabel: String,
    onConnect: () -> Unit,
    onCancel: () -> Unit,
    withoutAccount: Boolean = false,
    onUseWithoutAccount: (() -> Unit)? = null,
) {
    val done = state is AccountUiState.Connected
    val skipped = withoutAccount && state is AccountUiState.Disconnected
    val borderColor = if (done) VsSuccess.copy(alpha = 0.45f) else VsBorder
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeMd,
        color = VsSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceMark(kind, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = TextStyle(fontFamily = Inter, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = VsFg))
                    Text(if (skipped) tr("Du suchst deine Platten selbst", "You look up your records yourself") else role, style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsMuted))
                }
                if (skipped) {
                    dev.lsy.vinylscrobbler.ui.components.StatePill(tr("OHNE KONTO", "NO ACCOUNT"))
                } else {
                    AccountPill(state)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (skipped) {
                CardLink(tr("Doch mit Discogs verbinden", "Connect Discogs after all"), onClick = onConnect)
            } else {
                AccountBody(state, connectLabel, connectingLabel, onConnect, onCancel)
                val undecided = state is AccountUiState.Disconnected || state is AccountUiState.Error
                if (onUseWithoutAccount != null && undecided) {
                    Spacer(Modifier.height(Space.s1))
                    CardLink(tr("Ohne Discogs-Konto nutzen", "Use without a Discogs account"), onClick = onUseWithoutAccount)
                }
            }
        }
    }
}

@Composable
private fun CardLink(text: String, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = ShapeSm, color = Color.Transparent) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 13.dp),
            style = TextStyle(fontFamily = Inter, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = VsAccent, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
        )
    }
}

@Composable
private fun AccountPill(state: AccountUiState) {
    val (text, tone) = when (state) {
        is AccountUiState.Disconnected -> tr("GETRENNT", "DISCONNECTED") to dev.lsy.vinylscrobbler.ui.components.PillTone.Neutral
        is AccountUiState.Connecting -> tr("VERBINDE …", "CONNECTING …") to dev.lsy.vinylscrobbler.ui.components.PillTone.Neutral
        is AccountUiState.Connected -> tr("● AKTIV", "● ACTIVE") to dev.lsy.vinylscrobbler.ui.components.PillTone.Success
        is AccountUiState.Error -> tr("FEHLER", "ERROR") to dev.lsy.vinylscrobbler.ui.components.PillTone.Danger
    }
    dev.lsy.vinylscrobbler.ui.components.StatePill(text, tone)
}

@Composable
private fun AccountBody(
    state: AccountUiState,
    connectLabel: String,
    connectingLabel: String,
    onConnect: () -> Unit,
    onCancel: () -> Unit,
) {
    when (state) {
        is AccountUiState.Disconnected ->
            VsButton(text = connectLabel, onClick = onConnect)
        is AccountUiState.Connecting ->
            VsButton(
                text = connectingLabel,
                onClick = onCancel,
                loading = true,
                loadingCancels = true,
                onCancel = onCancel,
            )
        is AccountUiState.Connected ->
            DoneRow(title = state.title, meta = state.meta)
        is AccountUiState.Error -> {
            AlertRow(message = state.message)
            Spacer(Modifier.height(10.dp))
            VsButton(text = tr("Erneut versuchen", "Try again"), onClick = onConnect, variant = ButtonVariant.Retry)
        }
    }
}

@Composable
private fun DoneRow(title: String, meta: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(VsSuccess.copy(alpha = 0.06f), ShapeSm)
            .border(1.dp, VsSuccess.copy(alpha = 0.30f), ShapeSm)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(26.dp).background(VsSuccess, androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = TextStyle(fontFamily = Inter, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = VsFg))
            Spacer(Modifier.height(2.dp))
            Text(meta, style = TextStyle(fontFamily = VsMono, fontSize = 11.sp, letterSpacing = 0.04.em, color = VsFg2))
        }
    }
}

@Composable
private fun AlertRow(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(VsDanger.copy(alpha = 0.05f), ShapeSm)
            .border(1.dp, VsDanger.copy(alpha = 0.32f), ShapeSm)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = VsDanger,
            modifier = Modifier.size(16.dp).padding(top = 1.dp),
        )
        Text(
            text = message,
            style = TextStyle(fontFamily = Inter, fontSize = 13.sp, lineHeight = 19.sp, color = VsDanger),
        )
    }
}

@Composable
private fun KofiLink(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .dashedBorder(color = VsKofi.copy(alpha = 0.45f), radius = RadiusSm),
        shape = ShapeSm,
        color = VsKofi.copy(alpha = 0.05f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = VsKofi, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(Space.s2))
            Text(
                text = tr("Kostenlos & werbefrei — unterstütze das Projekt auf Ko-fi", "Free & ad-free — support the project on Ko-fi"),
                style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, lineHeight = 17.sp, color = VsFg2),
            )
        }
    }
}

@Composable
private fun ConnectActionBar(
    state: ConnectUiState,
    onContinue: () -> Unit,
    onStartDemo: () -> Unit,
) {
    val enabled = state.canContinue
    val syncing = state.syncingCollection
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = VsBg.copy(alpha = 0.88f),
    ) {
        Column(Modifier.padding(start = Space.s5, end = Space.s5, top = 12.dp, bottom = 18.dp)) {
            VsButton(
                text = when {
                    state.toSearch -> tr("Weiter zur Suche", "Continue to search")
                    syncing -> tr("Sammlung wird geladen …", "Loading collection …")
                    else -> tr("Weiter zur Sammlung", "Continue to collection")
                },
                onClick = onContinue,
                variant = ButtonVariant.Primary,
                minHeight = 54.dp,
                enabled = enabled,
                loading = syncing,
            )
            Spacer(Modifier.height(Space.s2))
            Text(
                text = when {
                    enabled && state.toSearch -> tr("Bereit. Welche Platte liegt auf?", "Ready. What's on the turntable?")
                    enabled -> tr("Bereit — deine Sammlung wartet", "Ready — your collection is waiting")
                    state.toSearch || state.discogs is AccountUiState.Connected -> tr("Verbinde noch Last.fm", "Connect Last.fm to continue")
                    state.lastFm is AccountUiState.Connected -> tr("Wähle noch, ob mit oder ohne Discogs", "Choose with or without Discogs to continue")
                    else -> tr("Verbinde Last.fm und wähle, ob mit oder ohne Discogs", "Connect Last.fm and choose with or without Discogs")
                },
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, color = VsMuted, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            )
            // Escape hatch for anyone without both accounts — reviewers included.
            if (!enabled) {
                Spacer(Modifier.height(Space.s3))
                DemoLink(onClick = onStartDemo, enabled = !syncing)
            }
        }
    }
}

@Composable
private fun DemoLink(onClick: () -> Unit, enabled: Boolean) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = ShapePill,
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, VsBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, tint = VsFg2, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(Space.s2))
            Text(
                text = tr("Erst umsehen — Demo-Sammlung öffnen", "Just looking — open the demo collection"),
                style = TextStyle(fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = VsFg2),
            )
        }
    }
}
