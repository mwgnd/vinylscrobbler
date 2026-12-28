package dev.lsy.vinylscrobbler.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.lsy.vinylscrobbler.ThemeMode
import dev.lsy.vinylscrobbler.domain.model.DiscogsAccount
import dev.lsy.vinylscrobbler.i18n.LanguagePref
import dev.lsy.vinylscrobbler.i18n.CurrentLang
import dev.lsy.vinylscrobbler.i18n.pick
import dev.lsy.vinylscrobbler.domain.model.LastFmAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val Context.dataStore by preferencesDataStore(name = "vinylscrobbler")

class SettingsStore(private val store: DataStore<Preferences>) {

    constructor(context: Context) : this(context.dataStore)

    private object Keys {
        val DISCOGS_CONNECTED = booleanPreferencesKey("discogs_connected")
        val DISCOGS_USERNAME = stringPreferencesKey("discogs_username")
        val DISCOGS_RECORDS = intPreferencesKey("discogs_records")
        val DISCOGS_TOKEN = stringPreferencesKey("discogs_token")
        val DISCOGS_TOKEN_SECRET = stringPreferencesKey("discogs_token_secret")
        val DISCOGS_RT_TOKEN = stringPreferencesKey("discogs_rt_token")
        val DISCOGS_RT_SECRET = stringPreferencesKey("discogs_rt_secret")

        val LASTFM_CONNECTED = booleanPreferencesKey("lastfm_connected")
        val LASTFM_USERNAME = stringPreferencesKey("lastfm_username")
        val LASTFM_SESSION_KEY = stringPreferencesKey("lastfm_session_key")
        val LASTFM_REQUEST_TOKEN = stringPreferencesKey("lastfm_request_token")

        val PREF_PRESELECT_ALL = booleanPreferencesKey("pref_preselect_all")
        val PREF_SHOW_OVERLAY = booleanPreferencesKey("pref_show_overlay")
        val PREF_ANONYMOUS_STATS = booleanPreferencesKey("pref_anonymous_stats")
        val PREF_THEME_MODE = stringPreferencesKey("pref_theme_mode")
        val PREF_LANGUAGE = stringPreferencesKey("pref_language")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val WITHOUT_DISCOGS = booleanPreferencesKey("without_discogs")
        val TRIAL_START_MILLIS = longPreferencesKey("trial_start_millis")
        val ENTITLEMENT_SKU = stringPreferencesKey("entitlement_sku")
        val LAST_SEEN_VERSION = intPreferencesKey("last_seen_version")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
    }

    val discogsAccount: Flow<DiscogsAccount?> = store.data.map { p ->
        if (p[Keys.DISCOGS_CONNECTED] == true) {
            DiscogsAccount(
                username = p[Keys.DISCOGS_USERNAME].orEmpty().ifEmpty { pick(CurrentLang.value, "unbekannt", "unknown") },
                recordCount = p[Keys.DISCOGS_RECORDS] ?: 0,
            )
        } else null
    }

    val lastFmAccount: Flow<LastFmAccount?> = store.data.map { p ->
        if (p[Keys.LASTFM_CONNECTED] == true) {
            LastFmAccount(
                username = p[Keys.LASTFM_USERNAME].orEmpty().ifEmpty { pick(CurrentLang.value, "unbekannt", "unknown") },
            )
        } else null
    }

    val lastFmSessionKey: Flow<String?> = store.data.map { it[Keys.LASTFM_SESSION_KEY] }

    val preselectAll: Flow<Boolean> = store.data.map { it[Keys.PREF_PRESELECT_ALL] ?: false }

    val showOverlay: Flow<Boolean> = store.data.map { it[Keys.PREF_SHOW_OVERLAY] ?: true }

    val lastSyncMillis: Flow<Long> = store.data.map { it[Keys.LAST_SYNC_MILLIS] ?: 0L }

    /**
     * Set while the user browses the sample collection instead of their own. Independent of the
     * build-time fallback in the service locator: the keys can be present and the user still has
     * no connected accounts.
     */
    val demoMode: Flow<Boolean> = store.data.map { it[Keys.DEMO_MODE] == true }

    suspend fun setDemoMode(value: Boolean) = store.edit { it[Keys.DEMO_MODE] = value }

    /** The user looks records up instead of loading a collection. Connecting Discogs ends it. */
    val withoutDiscogs: Flow<Boolean> = store.data.map { it[Keys.WITHOUT_DISCOGS] == true }

    suspend fun setWithoutDiscogs(value: Boolean) = store.edit { it[Keys.WITHOUT_DISCOGS] = value }

    /**
     * Last value seen on [discogsToken]. The OAuth interceptor signs requests from an OkHttp
     * thread and cannot suspend, so it reads this instead of doing a DataStore read per request.
     * Kept warm by a collector in the service locator.
     */
    @Volatile
    var cachedDiscogsToken: Pair<String, String>? = null
        private set

    val discogsToken: Flow<Pair<String, String>?> = store.data.map { p ->
        val token = p[Keys.DISCOGS_TOKEN]
        val secret = p[Keys.DISCOGS_TOKEN_SECRET]
        if (!token.isNullOrEmpty() && !secret.isNullOrEmpty()) token to secret else null
    }.onEach { cachedDiscogsToken = it }

    suspend fun setDiscogsConnected(account: DiscogsAccount, token: String? = null, tokenSecret: String? = null) {
        store.edit { p ->
            p[Keys.DISCOGS_CONNECTED] = true
            p.remove(Keys.WITHOUT_DISCOGS)
            p[Keys.DISCOGS_USERNAME] = account.username
            p[Keys.DISCOGS_RECORDS] = account.recordCount
            if (token != null) p[Keys.DISCOGS_TOKEN] = token
            if (tokenSecret != null) p[Keys.DISCOGS_TOKEN_SECRET] = tokenSecret
        }
    }

    suspend fun setDiscogsRecordCount(count: Int) {
        store.edit { it[Keys.DISCOGS_RECORDS] = count }
    }

    suspend fun disconnectDiscogs() {
        store.edit { p ->
            p[Keys.DISCOGS_CONNECTED] = false
            p.remove(Keys.DISCOGS_USERNAME)
            p.remove(Keys.DISCOGS_RECORDS)
            p.remove(Keys.DISCOGS_TOKEN)
            p.remove(Keys.DISCOGS_TOKEN_SECRET)
            p.remove(Keys.DISCOGS_RT_TOKEN)
            p.remove(Keys.DISCOGS_RT_SECRET)
        }
    }

    suspend fun setDiscogsRequestToken(token: String, secret: String) {
        store.edit { p ->
            p[Keys.DISCOGS_RT_TOKEN] = token
            p[Keys.DISCOGS_RT_SECRET] = secret
        }
    }

    suspend fun getDiscogsRequestToken(): Pair<String, String>? {
        val p = store.data.first()
        val token = p[Keys.DISCOGS_RT_TOKEN]
        val secret = p[Keys.DISCOGS_RT_SECRET]
        return if (!token.isNullOrEmpty() && !secret.isNullOrEmpty()) token to secret else null
    }

    suspend fun clearDiscogsRequestToken() {
        store.edit { p ->
            p.remove(Keys.DISCOGS_RT_TOKEN)
            p.remove(Keys.DISCOGS_RT_SECRET)
        }
    }

    suspend fun setDiscogsAccessToken(token: String, secret: String) {
        store.edit { p ->
            p[Keys.DISCOGS_TOKEN] = token
            p[Keys.DISCOGS_TOKEN_SECRET] = secret
        }
    }

    suspend fun setLastFmConnected(account: LastFmAccount, sessionKey: String? = null) {
        store.edit { p ->
            p[Keys.LASTFM_CONNECTED] = true
            p[Keys.LASTFM_USERNAME] = account.username
            if (sessionKey != null) p[Keys.LASTFM_SESSION_KEY] = sessionKey
        }
    }

    suspend fun disconnectLastFm() {
        store.edit { p ->
            p[Keys.LASTFM_CONNECTED] = false
            p.remove(Keys.LASTFM_USERNAME)
            p.remove(Keys.LASTFM_SESSION_KEY)
            p.remove(Keys.LASTFM_REQUEST_TOKEN)
        }
    }

    suspend fun setLastFmRequestToken(token: String) {
        store.edit { it[Keys.LASTFM_REQUEST_TOKEN] = token }
    }

    suspend fun getLastFmRequestToken(): String? {
        val token = store.data.first()[Keys.LASTFM_REQUEST_TOKEN]
        return token?.takeIf { it.isNotBlank() }
    }

    suspend fun clearLastFmRequestToken() {
        store.edit { it.remove(Keys.LASTFM_REQUEST_TOKEN) }
    }

    suspend fun setPreselectAll(value: Boolean) = store.edit { it[Keys.PREF_PRESELECT_ALL] = value }

    suspend fun setShowOverlay(value: Boolean) = store.edit { it[Keys.PREF_SHOW_OVERLAY] = value }

    /** Whether scrobbles are counted for the anonymous statistics. On until the user says no. */
    val anonymousStats: Flow<Boolean> = store.data.map { it[Keys.PREF_ANONYMOUS_STATS] ?: true }

    suspend fun setAnonymousStats(value: Boolean) = store.edit { it[Keys.PREF_ANONYMOUS_STATS] = value }

    val themeMode: Flow<ThemeMode> = store.data.map { ThemeMode.fromString(it[Keys.PREF_THEME_MODE]) }

    suspend fun setThemeMode(mode: ThemeMode) = store.edit { it[Keys.PREF_THEME_MODE] = mode.name }

    val languagePref: Flow<LanguagePref> = store.data.map { LanguagePref.fromString(it[Keys.PREF_LANGUAGE]) }

    suspend fun setLanguagePref(pref: LanguagePref) = store.edit { it[Keys.PREF_LANGUAGE] = pref.name }

    val trialStartMillis: Flow<Long> = store.data.map { it[Keys.TRIAL_START_MILLIS] ?: 0L }

    val ownedSku: Flow<String> = store.data.map { it[Keys.ENTITLEMENT_SKU].orEmpty() }

    suspend fun setTrialStart(millis: Long) = store.edit { it[Keys.TRIAL_START_MILLIS] = millis }

    suspend fun setOwnedSku(sku: String) = store.edit { it[Keys.ENTITLEMENT_SKU] = sku }

    /** The version whose release notes were seen last, null until the first start that keeps track. */
    val lastSeenVersion: Flow<Int?> = store.data.map { it[Keys.LAST_SEEN_VERSION] }

    suspend fun setLastSeenVersion(versionCode: Int) = store.edit { it[Keys.LAST_SEEN_VERSION] = versionCode }

    suspend fun setLastSync(millis: Long) = store.edit { it[Keys.LAST_SYNC_MILLIS] = millis }

    suspend fun resetAll() {
        val keepTrial = store.data.first()[Keys.TRIAL_START_MILLIS]
        val keepSku = store.data.first()[Keys.ENTITLEMENT_SKU]
        val keepSeen = lastSeenVersion.first()
        // Someone who opted out of the statistics did not ask to be counted again.
        val keepStatsOff = !anonymousStats.first()
        store.edit { p ->
            p.clear()
            if (keepTrial != null) p[Keys.TRIAL_START_MILLIS] = keepTrial
            if (!keepSku.isNullOrEmpty()) p[Keys.ENTITLEMENT_SKU] = keepSku
            if (keepSeen != null) p[Keys.LAST_SEEN_VERSION] = keepSeen
            if (keepStatsOff) p[Keys.PREF_ANONYMOUS_STATS] = false
        }
    }
}
