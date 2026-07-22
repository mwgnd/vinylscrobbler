package dev.lsy.vinylscrobbler.data.entitlement

import dev.lsy.vinylscrobbler.BuildConfig
import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class Entitlement(private val settings: SettingsStore) {

    val trialStartMillis: Flow<Long> = settings.trialStartMillis
    val ownedSku: Flow<String> = settings.ownedSku

    suspend fun ensureTrialStarted() {
        if (!PAYWALL_ACTIVE) return
        if (settings.trialStartMillis.first() <= 0L) {
            settings.setTrialStart(System.currentTimeMillis())
        }
    }

    suspend fun markOwned(sku: String) {
        if (sku.isNotBlank()) settings.setOwnedSku(sku)
    }

    companion object {
        /**
         * Master switch for monetization. While false the app is free for everyone: no trial
         * clock is started and the paywall never shows, but all of the billing, trial and
         * entitlement code stays live so flipping this back to true is the only change needed.
         *
         * The trial deliberately does not start while this is false — otherwise every existing
         * user would already be past their 30 days the moment the paywall is switched on.
         * `PREVIEW_PAYWALL` in local.properties still forces the paywall for development.
         */
        const val PAYWALL_ENABLED = false

        /**
         * True when any paywall machinery should run at all — real monetization, or the
         * development preview. Everything paywall-related hangs off this: the Play Billing
         * connection, the trial clock and the paywall screen itself.
         */
        val PAYWALL_ACTIVE: Boolean get() = PAYWALL_ENABLED || BuildConfig.PREVIEW_PAYWALL

        const val TRIAL_DAYS = 30
        private val TRIAL_MILLIS = TRIAL_DAYS * 24L * 60L * 60L * 1000L

        fun trialActive(startMillis: Long, now: Long): Boolean =
            startMillis > 0L && now - startMillis < TRIAL_MILLIS

        fun daysLeft(startMillis: Long, now: Long): Int {
            if (startMillis <= 0L) return TRIAL_DAYS
            val remaining = TRIAL_MILLIS - (now - startMillis)
            val days = (remaining + 24L * 60L * 60L * 1000L - 1) / (24L * 60L * 60L * 1000L)
            return days.toInt().coerceIn(0, TRIAL_DAYS)
        }
    }
}
