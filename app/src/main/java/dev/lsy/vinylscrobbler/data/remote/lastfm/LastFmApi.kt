package dev.lsy.vinylscrobbler.data.remote.lastfm

import com.google.gson.JsonObject
import retrofit2.http.FieldMap
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface LastFmApi {

    @FormUrlEncoded
    @POST("2.0/")
    suspend fun call(@FieldMap params: Map<String, @JvmSuppressWildcards String>): JsonObject
}
