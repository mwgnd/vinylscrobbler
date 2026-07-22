package dev.lsy.vinylscrobbler.ui.screens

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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.lsy.vinylscrobbler.billing.SupporterProducts
import dev.lsy.vinylscrobbler.i18n.LanguagePref
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.components.ButtonVariant
import dev.lsy.vinylscrobbler.ui.components.LanguagePicker
import dev.lsy.vinylscrobbler.ui.components.VinylDisc
import dev.lsy.vinylscrobbler.ui.components.VsButton
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.ShapePill
import dev.lsy.vinylscrobbler.ui.theme.ShapeSm
import dev.lsy.vinylscrobbler.ui.theme.Space
import dev.lsy.vinylscrobbler.ui.theme.VsAccent
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsDanger
import dev.lsy.vinylscrobbler.ui.theme.VsFg
import dev.lsy.vinylscrobbler.ui.theme.VsKofi
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsMuted
import dev.lsy.vinylscrobbler.ui.theme.VsSurface

@Composable
fun PaywallScreen(
    trialActive: Boolean,
    daysLeft: Int,
    ready: Boolean,
    error: String?,
    languagePref: LanguagePref,
    onPickLanguage: (LanguagePref) -> Unit,
    priceFor: (String) -> String?,
    onPurchase: (String) -> Unit,
    onRestore: () -> Unit,
    onOpenKofi: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.s5, vertical = Space.s4),
    ) {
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

        Spacer(Modifier.height(28.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            VinylDisc(modifier = Modifier.size(96.dp))
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = "VinylScrobbler",
                    style = TextStyle(fontFamily = Inter, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.03).em, color = VsFg),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tr("Platten scrobbeln, ganz ohne Werbung.", "Scrobble your records, ad-free."),
                    style = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = VsMuted),
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        TrialBanner(trialActive = trialActive, daysLeft = daysLeft)
        Spacer(Modifier.height(18.dp))

        Text(
            text = tr(
                "30 Tage kostenlos testen. Danach einmalig zahlen – so viel du magst. Damit bleiben Server, Store-Gebühr und die Entwicklung am Laufen.",
                "Try it free for 30 days. After that, pay once – as much as you like. It keeps the store fee, hosting and development running.",
            ),
            style = TextStyle(fontFamily = Inter, fontSize = 13.5.sp, lineHeight = 20.sp, color = VsMuted),
        )

        Spacer(Modifier.height(20.dp))

        SupporterProducts.TIERS.forEachIndexed { index, tier ->
            val price = priceFor(tier.sku) ?: tr("ca. ${tier.fallback} €", "~€${tier.fallback}")
            VsButton(
                text = if (index == 0) tr("Einmalig $price · loslegen", "One-time $price · get started") else tr("Einmalig $price", "One-time $price"),
                onClick = { onPurchase(tier.sku) },
                variant = if (index == 0) ButtonVariant.Primary else ButtonVariant.Default,
                enabled = ready,
                minHeight = 52.dp,
            )
            Spacer(Modifier.height(10.dp))
        }

        if (!ready) {
            Text(
                text = tr("Verbinde mit Google Play …", "Connecting to Google Play …"),
                style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, letterSpacing = 0.06.em, color = VsMuted),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
        }

        VsButton(
            text = tr("Bereits gekauft? Wiederherstellen", "Already bought? Restore"),
            onClick = onRestore,
            variant = ButtonVariant.Default,
            enabled = ready,
            minHeight = 46.dp,
        )

        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = error,
                style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, color = VsDanger),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(22.dp))
        KofiButton(onClick = onOpenKofi)

        Spacer(Modifier.height(18.dp))
        Text(
            text = tr(
                "Die App wird Open Source. Wenn du kannst, zahl fair – danke.",
                "This app will be open source. If you can, pay fair – thank you.",
            ),
            style = TextStyle(fontFamily = Inter, fontSize = 11.5.sp, lineHeight = 17.sp, color = VsMuted),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Space.s4))
    }
}

@Composable
private fun TrialBanner(trialActive: Boolean, daysLeft: Int) {
    val (label, accent) = if (trialActive) {
        tr("Testphase · noch $daysLeft ${if (daysLeft == 1) "Tag" else "Tage"}", "Trial · $daysLeft ${if (daysLeft == 1) "day" else "days"} left") to VsAccent
    } else {
        tr("Testphase beendet", "Trial ended") to VsDanger
    }
    Surface(shape = ShapePill, color = accent.copy(alpha = 0.10f), border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.40f))) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(if (trialActive) Icons.Rounded.Favorite else Icons.Rounded.Lock, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(label, style = TextStyle(fontFamily = VsMono, fontSize = 11.sp, letterSpacing = 0.06.em, color = accent))
        }
    }
}

@Composable
private fun KofiButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ShapeSm,
        color = VsKofi.copy(alpha = 0.06f),
        border = androidx.compose.foundation.BorderStroke(1.dp, VsKofi.copy(alpha = 0.40f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = VsKofi, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(Space.s2))
            Text(
                text = tr("Lieber Ko-fi? Auch gut – danke.", "Prefer Ko-fi? Also great – thanks."),
                style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, lineHeight = 17.sp, color = VsFg),
            )
        }
    }
}
