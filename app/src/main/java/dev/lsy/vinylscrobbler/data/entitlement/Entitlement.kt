package dev.lsy.vinylscrobbler.data.entitlement

import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class Entitlement(private val settings: SettingsStore) {

    val trialStartMillis: Flow<Long> = settings.trialStartMillis
    val ownedSku: Flow<String> = settings.ownedSku

    suspend fun ensureTrialStarted() {
        if (settings.trialStartMillis.first() <= 0L) {
            settings.setTrialStart(System.currentTimeMillis())
        }
    }

    suspend fun markOwned(sku: String) {
        if (sku.isNotBlank()) settings.setOwnedSku(sku)
    }

    companion object {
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
