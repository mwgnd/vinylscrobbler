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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dev.lsy.vinylscrobbler.BuildConfig
import dev.lsy.vinylscrobbler.ThemeMode
import dev.lsy.vinylscrobbler.data.auth.AuthScheme
import dev.lsy.vinylscrobbler.data.entitlement.Entitlement
import dev.lsy.vinylscrobbler.i18n.Lang
import dev.lsy.vinylscrobbler.i18n.LanguagePref
import dev.lsy.vinylscrobbler.i18n.LocalLang
import dev.lsy.vinylscrobbler.i18n.CurrentLang
import dev.lsy.vinylscrobbler.ui.nav.AppNavHost
import dev.lsy.vinylscrobbler.ui.nav.Routes
import dev.lsy.vinylscrobbler.ui.screens.PaywallScreen
import dev.lsy.vinylscrobbler.ui.theme.VinylTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {

    private val locator by lazy { (application as VinylScrobblerApp).locator }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val (startDestination, trialStartInitial, ownedSkuInitial) = runBlocking {
            locator.entitlement.ensureTrialStarted()
            val discogs = locator.settingsRepository.discogsAccount.first()
            val lastFm = locator.settingsRepository.lastFmAccount.first()
            val destination = if (discogs != null && lastFm != null) Routes.COLLECTION else Routes.CONNECT
            Triple(destination, locator.settings.trialStartMillis.first(), locator.settings.ownedSku.first())
        }

        locator.billing.start()

        setContent {
            val mode by locator.settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val lang by locator.settingsRepository.language.collectAsStateWithLifecycle(initialValue = Lang.DE)
            val langPref by locator.settingsRepository.languagePref.collectAsStateWithLifecycle(initialValue = LanguagePref.SYSTEM)
            val trialStart by locator.entitlement.trialStartMillis.collectAsStateWithLifecycle(initialValue = trialStartInitial)
            val ownedSku by locator.entitlement.ownedSku.collectAsStateWithLifecycle(initialValue = ownedSkuInitial)
            val billingReady by locator.billing.ready.collectAsStateWithLifecycle(initialValue = false)
            var billingError by remember { mutableStateOf<String?>(null) }
            val scope = rememberCoroutineScope()
            val uriHandler = LocalUriHandler.current

            LaunchedEffect(Unit) {
                locator.billing.error.collect { billingError = it }
            }
            LaunchedEffect(lang) {
                CurrentLang.value = lang
            }

            val now = remember { System.currentTimeMillis() }
            val forceLocked = BuildConfig.PREVIEW_PAYWALL
            val unlocked = !forceLocked && (BuildConfig.DEBUG || ownedSku.isNotBlank() || Entitlement.trialActive(trialStart, now))

            VinylTheme(mode) {
                CompositionLocalProvider(LocalLang provides lang) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
                            if (unlocked) {
                                AppNavHost(startDestination = startDestination)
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
                                    onOpenKofi = { uriHandler.openUri("https://ko-fi.com/") },
                                )
                            }
                        }
                    }
                }
            }
        }

        handleAuthIntent(intent)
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
            lifecycleScope.launch { locator.authCoordinator.completeDiscogs(requestToken, verifier) }
            setIntent(Intent())
        }
    }
}
