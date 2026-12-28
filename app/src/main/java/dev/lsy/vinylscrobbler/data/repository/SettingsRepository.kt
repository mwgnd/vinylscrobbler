package dev.lsy.vinylscrobbler.data.repository

import android.content.Context
import coil.Coil
import dev.lsy.vinylscrobbler.ThemeMode
import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import dev.lsy.vinylscrobbler.i18n.Lang
import dev.lsy.vinylscrobbler.i18n.LanguagePref
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class SettingsRepository(
    private val context: Context,
    private val settings: SettingsStore,
) {

    val preselectAll = settings.preselectAll
    val showOverlay = settings.showOverlay
    val anonymousStats = settings.anonymousStats
    val themeMode = settings.themeMode
    val languagePref = settings.languagePref
    val language: Flow<Lang> = settings.languagePref.map { pref ->
        when (pref) {
            LanguagePref.DE -> Lang.DE
            LanguagePref.EN -> Lang.EN
            LanguagePref.SYSTEM -> if (Locale.getDefault().language == "de") Lang.DE else Lang.EN
        }
    }
    val lastSyncMillis = settings.lastSyncMillis
    val discogsAccount = settings.discogsAccount
    val lastFmAccount = settings.lastFmAccount
    val demoMode = settings.demoMode
    val withoutDiscogs = settings.withoutDiscogs

    suspend fun setDemoMode(value: Boolean) = settings.setDemoMode(value)

    suspend fun setWithoutDiscogs(value: Boolean) = settings.setWithoutDiscogs(value)

    suspend fun setPreselectAll(value: Boolean) = settings.setPreselectAll(value)

    suspend fun setShowOverlay(value: Boolean) = settings.setShowOverlay(value)

    suspend fun setAnonymousStats(value: Boolean) = settings.setAnonymousStats(value)

    suspend fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)

    suspend fun setLanguagePref(pref: LanguagePref) = settings.setLanguagePref(pref)

    suspend fun cacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        val dirs = listOfNotNull(context.cacheDir, context.externalCacheDir, databasesDir())
        dirs.sumOf { dir -> dir.walkTopDown().filter { it.isFile }.sumOf { it.length() } }
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        Coil.imageLoader(context).diskCache?.clear()
        context.cacheDir?.deleteRecursively()
        context.externalCacheDir?.deleteRecursively()
    }

    suspend fun resetAll() = settings.resetAll()

    private fun databasesDir(): File? = context.getDatabasePath("vinyl.db")?.parentFile
}
