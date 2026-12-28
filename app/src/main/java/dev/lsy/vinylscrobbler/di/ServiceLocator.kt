package dev.lsy.vinylscrobbler.di

import android.content.Context
import androidx.room.Room
import dev.lsy.vinylscrobbler.BuildConfig
import dev.lsy.vinylscrobbler.billing.BillingRepository
import dev.lsy.vinylscrobbler.data.Config
import dev.lsy.vinylscrobbler.data.auth.AuthCoordinator
import dev.lsy.vinylscrobbler.data.db.MIGRATION_1_2
import dev.lsy.vinylscrobbler.data.db.MIGRATION_2_3
import dev.lsy.vinylscrobbler.data.db.MIGRATION_3_4
import dev.lsy.vinylscrobbler.data.db.MIGRATION_4_5
import dev.lsy.vinylscrobbler.data.db.VinylDatabase
import dev.lsy.vinylscrobbler.data.entitlement.Entitlement
import dev.lsy.vinylscrobbler.data.log.ActivityLog
import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsApi
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsKeyInterceptor
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsOAuthClient
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsSearchApi
import dev.lsy.vinylscrobbler.data.remote.discogs.OAuth1Interceptor
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmApi
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmClient
import dev.lsy.vinylscrobbler.data.repository.AccountsRepository
import dev.lsy.vinylscrobbler.data.repository.CollectionRepository
import dev.lsy.vinylscrobbler.data.repository.RecordSearch
import dev.lsy.vinylscrobbler.data.repository.ScrobbleRepository
import dev.lsy.vinylscrobbler.data.repository.SearchRepository
import dev.lsy.vinylscrobbler.data.repository.SettingsRepository
import dev.lsy.vinylscrobbler.data.stats.HttpScrobbleCounter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ServiceLocator(context: Context) {

    private val appContext = context.applicationContext

    init {
        ActivityLog.initialize(appContext)
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settings = SettingsStore(appContext)

    init {
        // Keeps SettingsStore.cachedDiscogsToken warm so the OAuth interceptor never has to
        // block an OkHttp thread on a DataStore read.
        appScope.launch { settings.discogsToken.collect { } }
    }

    private val database: VinylDatabase =
        Room.databaseBuilder(appContext, VinylDatabase::class.java, "vinyl.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .build()

    private val baseHttp: OkHttpClient = OkHttpClient.Builder()
        .apply {
            // Request URLs carry OAuth params — never log them on user devices.
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            }
        }
        .build()

    private val discogsOAuth: DiscogsOAuthClient? =
        if (Config.hasDiscogsKeys) DiscogsOAuthClient(baseHttp, Config.discogsConsumerKey, Config.discogsConsumerSecret) else null

    private val discogsApi: DiscogsApi? =
        if (Config.hasDiscogsKeys) buildDiscogsApi() else null

    private val lastFmClient: LastFmClient? =
        if (Config.hasLastFmKeys) buildLastFmClient() else null

    val demoMode: Boolean = discogsApi == null || lastFmClient == null

    private val scrobbleCounter = HttpScrobbleCounter.create(baseHttp, Config.statsUrl, Config.statsToken)

    /** False in builds without a counter. There is nothing to switch off then. */
    val hasStats: Boolean = scrobbleCounter != null

    val collectionRepository = CollectionRepository(database.collectionDao(), discogsApi, settings)
    val searchRepository: RecordSearch = SearchRepository(if (Config.hasDiscogsKeys) buildDiscogsSearchApi() else null)
    val accountsRepository = AccountsRepository(discogsApi, lastFmClient, settings)
    val scrobbleRepository = ScrobbleRepository(lastFmClient, settings, database.scrobbleDao(), scrobbleCounter)
    val settingsRepository = SettingsRepository(appContext, settings)
    val entitlement = Entitlement(settings)
    val billing = BillingRepository(appContext, entitlement)
    val authCoordinator = AuthCoordinator(settings, accountsRepository, discogsOAuth, discogsApi, lastFmClient)

    private fun buildDiscogsApi(): DiscogsApi {
        val oauth = OAuth1Interceptor(
            consumerKey = Config.discogsConsumerKey,
            consumerSecret = Config.discogsConsumerSecret,
            // Falls back to a blocking read only on the very first request of a cold start,
            // before the cache collector above has emitted.
            tokenProvider = { settings.cachedDiscogsToken ?: runBlocking { settings.discogsToken.first() } },
        )
        return discogsRetrofit(oauth).create(DiscogsApi::class.java)
    }

    private fun buildDiscogsSearchApi(): DiscogsSearchApi =
        discogsRetrofit(DiscogsKeyInterceptor(Config.discogsConsumerKey, Config.discogsConsumerSecret))
            .create(DiscogsSearchApi::class.java)

    private fun discogsRetrofit(auth: Interceptor): Retrofit = Retrofit.Builder()
        .baseUrl("https://api.discogs.com/")
        .client(baseHttp.newBuilder().addInterceptor(auth).build())
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private fun buildLastFmClient(): LastFmClient {
        val api = Retrofit.Builder()
            .baseUrl("https://ws.audioscrobbler.com/")
            .client(baseHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LastFmApi::class.java)
        return LastFmClient(api, Config.lastFmApiKey, Config.lastFmApiSecret)
    }
}
