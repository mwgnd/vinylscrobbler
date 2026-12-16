package dev.lsy.vinylscrobbler.data.remote.lastfm

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class LastFmFailureTest {

    private fun httpError(body: String) =
        HttpException(Response.error<Any>(403, body.toResponseBody("application/json".toMediaType())))

    @Test
    fun `an error body can only be read once`() {
        // The reason lastFmFailure() exists: reading the body a second time yields nothing.
        val error = httpError("""{"error":14,"message":"Unauthorized Token"}""")
        error.response()!!.errorBody()!!.string()

        assertEquals("", error.response()!!.errorBody()!!.string())
    }

    @Test
    fun `reads both the code and the message from one error body`() {
        val failure = httpError("""{"error":4,"message":"Invalid authentication token supplied"}""").lastFmFailure()

        assertEquals(4, failure.code)
        assertEquals("Invalid authentication token supplied", failure.message)
    }

    @Test
    fun `anything other than an http error carries no code or message`() {
        val failure = IllegalStateException("boom").lastFmFailure()

        assertNull(failure.code)
        assertNull(failure.message)
    }
}
