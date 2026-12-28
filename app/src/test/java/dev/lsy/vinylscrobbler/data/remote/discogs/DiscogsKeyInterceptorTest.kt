package dev.lsy.vinylscrobbler.data.remote.discogs

import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test

class DiscogsKeyInterceptorTest {

    @Test
    fun `the key travels in the header and never in the url`() {
        lateinit var sent: Request
        val client = OkHttpClient.Builder()
            .addInterceptor(DiscogsKeyInterceptor("app-key", "app-secret"))
            .addInterceptor { chain ->
                sent = chain.request()
                Response.Builder().request(sent).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                    .body("{}".toResponseBody(null)).build()
            }
            .build()

        client.newCall(Request.Builder().url("https://api.discogs.com/database/search?q=a").build()).execute().close()

        assertEquals("Discogs key=app-key, secret=app-secret", sent.header("Authorization"))
        assertEquals("VinylScrobbler/1.0", sent.header("User-Agent"))
        assertEquals("https://api.discogs.com/database/search?q=a", sent.url.toString())
    }
}
