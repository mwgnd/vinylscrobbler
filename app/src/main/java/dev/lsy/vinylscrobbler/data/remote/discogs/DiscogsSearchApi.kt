package dev.lsy.vinylscrobbler.data.remote.discogs

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** The part of Discogs that works without a user account. A "master" is an album, a "release" one pressing. */
interface DiscogsSearchApi {

    @GET("database/search")
    suspend fun search(
        @Query("q") query: String,
        @Query("type") type: String,
        @Query("format") format: String = "Vinyl",
        @Query("per_page") perPage: Int,
    ): DiscogsSearchResponse

    @GET("masters/{id}")
    suspend fun master(@Path("id") id: Long): DiscogsRelease

    @GET("releases/{id}")
    suspend fun release(@Path("id") id: Long): DiscogsRelease
}
