package dev.lsy.vinylscrobbler

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lsy.vinylscrobbler.BuildConfig
import dev.lsy.vinylscrobbler.ThemeMode
import dev.lsy.vinylscrobbler.data.Config
import dev.lsy.vinylscrobbler.data.auth.AuthScheme
import dev.lsy.vinylscrobbler.data.entitlement.Entitlement
import dev.lsy.vinylscrobbler.data.news.ReleaseNotes
import dev.lsy.vinylscrobbler.data.news.unseenReleases
import dev.lsy.vinylscrobbler.i18n.Lang
import dev.lsy.vinylscrobbler.i18n.LanguagePref
import dev.lsy.vinylscrobbler.i18n.LocalLang
import dev.lsy.vinylscrobbler.i18n.CurrentLang
import dev.lsy.vinylscrobbler.ui.nav.AppNavHost
import dev.lsy.vinylscrobbler.ui.nav.startRoute
import dev.lsy.vinylscrobbler.ui.screens.PaywallScreen
import dev.lsy.vinylscrobbler.ui.theme.VinylTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class Startup(
    val startDestination: String,
    val trialStart: Long,
    val ownedSku: String,
    val news: List<ReleaseNotes>,
)

class MainActivity : ComponentActivity() {

    private val locator by lazy { (application as VinylScrobblerApp).locator }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // A sign-in coming back from the browser is not the moment for release notes.
        val signingIn = intent?.data != null

        // Nothing is purchasable in-app while the paywall is off, so skip the Play Billing
        // connection entirely rather than binding the service on every launch.
        if (Entitlement.PAYWALL_ACTIVE) locator.billing.start()

        setContent {
            // Resolved off the main thread — DataStore does disk I/O on first read. Until it
            // lands we hold the background surface rather than blocking the first frame.
            var startup by remember { mutableStateOf<Startup?>(null) }
            LaunchedEffect(Unit) {
                startup = withContext(Dispatchers.IO) {
                    locator.entitlement.ensureTrialStarted()
                    val discogs = locator.settingsRepository.discogsAccount.first()
                    val lastFm = locator.settingsRepository.lastFmAccount.first()
                    val demo = locator.settingsRepository.demoMode.first()
                    val withoutDiscogs = locator.settingsRepository.withoutDiscogs.first()
                    Startup(
                        startDestination = startRoute(discogs != null, lastFm != null, demo, withoutDiscogs),
                        trialStart = locator.settings.trialStartMillis.first(),
                        ownedSku = locator.settings.ownedSku.first(),
                        news = if (signingIn) emptyList() else unseenNews(),
                    )
                }
            }

            val mode by locator.settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val lang by locator.settingsRepository.language.collectAsStateWithLifecycle(initialValue = Lang.DE)
            val langPref by locator.settingsRepository.languagePref.collectAsStateWithLifecycle(initialValue = LanguagePref.SYSTEM)
            val trialStartLive by locator.entitlement.trialStartMillis.collectAsStateWithLifecycle(initialValue = 0L)
            val ownedSkuLive by locator.entitlement.ownedSku.collectAsStateWithLifecycle(initialValue = "")
            // Fall back to the startup snapshot until the live flows have emitted, so an entitled
            // user never sees the paywall flash on a cold start.
            val trialStart = if (trialStartLive > 0L) trialStartLive else startup?.trialStart ?: 0L
            val ownedSku = ownedSkuLive.ifBlank { startup?.ownedSku.orEmpty() }
            val billingReady by locator.billing.ready.collectAsStateWithLifecycle(initialValue = false)
            var billingError by remember { mutableStateOf<String?>(null) }
            val scope = rememberCoroutineScope()
            val uriHandler = LocalUriHandler.current

            LaunchedEffect(Unit) {
                if (Entitlement.PAYWALL_ACTIVE) locator.billing.error.collect { billingError = it }
            }
            LaunchedEffect(lang) {
                CurrentLang.value = lang
            }

            // Re-read on resume: a process that stays alive across the trial boundary would
            // otherwise never lock.
            var now by remember { mutableStateOf(System.currentTimeMillis()) }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { now = System.currentTimeMillis() }
            val unlocked = when {
                BuildConfig.PREVIEW_PAYWALL -> false                 // dev preview: always show it
                !Entitlement.PAYWALL_ENABLED -> true                 // shipping free
                else -> BuildConfig.DEBUG || ownedSku.isNotBlank() || Entitlement.trialActive(trialStart, now)
            }

            VinylTheme(mode) {
                CompositionLocalProvider(LocalLang provides lang) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
                            val resolved = startup
                            if (resolved == null) {
                                // Still reading prefs — the themed background is already correct.
                            } else if (unlocked) {
                                AppNavHost(
                                    startDestination = resolved.startDestination,
                                    news = resolved.news,
                                    onNewsSeen = {
                                        startup = resolved.copy(news = emptyList())
                                        scope.launch { locator.settings.setLastSeenVersion(BuildConfig.VERSION_CODE) }
                                    },
                                )
                            } else {
                                PaywallScreen(
                                    trialActive = Entitlement.trialActive(trialStart, now),
                                    daysLeft = Entitlement.daysLeft(trialStart, now),
                                    ready = billingReady,
                                    error = billingError,
                                    languagePref = langPref,
                                    onPickLanguage = { pref -> scope.launch { locator.settingsRepository.setLanguagePref(pref) } },
                                    priceFor = { sku -> locator.billing.formattedPrice(sku) },
                                    onPurchase = { sku ->
                                        billingError = null
                                        locator.billing.purchase(this@MainActivity, sku)
                                    },
                                    onRestore = { scope.launch { locator.billing.restore() } },
                                    onOpenKofi = { uriHandler.openUri(Config.KOFI_URL) },
                                )
                            }
                        }
                    }
                }
            }
        }

        handleAuthIntent(intent)
    }

    /** Release notes the user has not seen. With nothing to show, this version counts as seen right away. */
    private suspend fun unseenNews(): List<ReleaseNotes> {
        val info = packageManager.getPackageInfo(packageName, 0)
        val news = unseenReleases(
            lastSeen = locator.settings.lastSeenVersion.first(),
            updated = info.firstInstallTime != info.lastUpdateTime,
            current = BuildConfig.VERSION_CODE,
        )
        if (news.isEmpty()) locator.settings.setLastSeenVersion(BuildConfig.VERSION_CODE)
        return news
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAuthIntent(intent)
    }

    private fun handleAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != AuthScheme.SCHEME || data.host != AuthScheme.HOST) return
        if (data.path == AuthScheme.DISCOGS_PATH) {
            val requestToken = data.getQueryParameter("oauth_token")
            val verifier = data.getQueryParameter("oauth_verifier")
            locator.authCoordinator.handleDiscogsCallback(requestToken, verifier)
            setIntent(Intent())
        }
    }
}
