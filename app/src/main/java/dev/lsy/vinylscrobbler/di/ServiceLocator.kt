package dev.lsy.vinylscrobbler.di

import android.content.Context
import androidx.room.Room
import dev.lsy.vinylscrobbler.billing.BillingRepository
import dev.lsy.vinylscrobbler.data.Config
import dev.lsy.vinylscrobbler.data.auth.AuthCoordinator
import dev.lsy.vinylscrobbler.data.db.MIGRATION_1_2
import dev.lsy.vinylscrobbler.data.db.VinylDatabase
import dev.lsy.vinylscrobbler.data.entitlement.Entitlement
import dev.lsy.vinylscrobbler.data.log.ActivityLog
import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsApi
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsOAuthClient
import dev.lsy.vinylscrobbler.data.remote.discogs.OAuth1Interceptor
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmApi
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmClient
import dev.lsy.vinylscrobbler.data.repository.AccountsRepository
import dev.lsy.vinylscrobbler.data.repository.CollectionRepository
import dev.lsy.vinylscrobbler.data.repository.ScrobbleRepository
import dev.lsy.vinylscrobbler.data.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ServiceLocator(context: Context) {

    private val appContext = context.applicationContext

    init {
        ActivityLog.initialize(appContext)
    }

    val settings = SettingsStore(appContext)

    private val database: VinylDatabase =
        Room.databaseBuilder(appContext, VinylDatabase::class.java, "vinyl.db")
            .addMigrations(MIGRATION_1_2)
            .build()

    private val baseHttp: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    private val discogsOAuth: DiscogsOAuthClient? =
        if (Config.hasDiscogsKeys) DiscogsOAuthClient(baseHttp, Config.discogsConsumerKey, Config.discogsConsumerSecret) else null

    private val discogsApi: DiscogsApi? =
        if (Config.hasDiscogsKeys) buildDiscogsApi() else null

    private val lastFmClient: LastFmClient? =
        if (Config.hasLastFmKeys) buildLastFmClient() else null

    val demoMode: Boolean = discogsApi == null || lastFmClient == null

    val collectionRepository = CollectionRepository(database.collectionDao(), discogsApi, settings)
    val accountsRepository = AccountsRepository(discogsApi, lastFmClient, settings)
    val scrobbleRepository = ScrobbleRepository(lastFmClient, settings, database.scrobbleDao())
    val settingsRepository = SettingsRepository(appContext, settings)
    val entitlement = Entitlement(settings)
    val billing = BillingRepository(appContext, entitlement)
    val authCoordinator = AuthCoordinator(settings, accountsRepository, discogsOAuth, discogsApi, lastFmClient)

    private fun buildDiscogsApi(): DiscogsApi {
        val oauth = OAuth1Interceptor(
            consumerKey = Config.discogsConsumerKey,
            consumerSecret = Config.discogsConsumerSecret,
            tokenProvider = { runBlocking { settings.discogsToken.first() } },
        )
        val client = baseHttp.newBuilder().addInterceptor(oauth).build()
        return Retrofit.Builder()
            .baseUrl("https://api.discogs.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DiscogsApi::class.java)
    }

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
