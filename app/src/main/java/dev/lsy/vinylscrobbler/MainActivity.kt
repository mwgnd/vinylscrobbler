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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dev.lsy.vinylscrobbler.ThemeMode
import dev.lsy.vinylscrobbler.data.auth.AuthScheme
import dev.lsy.vinylscrobbler.i18n.Lang
import dev.lsy.vinylscrobbler.i18n.LocalLang
import dev.lsy.vinylscrobbler.ui.nav.AppNavHost
import dev.lsy.vinylscrobbler.ui.nav.Routes
import dev.lsy.vinylscrobbler.ui.theme.VinylTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {

    private val locator by lazy { (application as VinylScrobblerApp).locator }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val startDestination = runBlocking {
            val discogs = locator.settingsRepository.discogsAccount.first()
            val lastFm = locator.settingsRepository.lastFmAccount.first()
            if (discogs != null && lastFm != null) Routes.COLLECTION else Routes.CONNECT
        }

        setContent {
            val mode by locator.settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val lang by locator.settingsRepository.language.collectAsStateWithLifecycle(initialValue = Lang.DE)
            VinylTheme(mode) {
                CompositionLocalProvider(LocalLang provides lang) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
                            AppNavHost(startDestination = startDestination)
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
