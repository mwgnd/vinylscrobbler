package dev.lsy.vinylscrobbler.data.remote.discogs

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface DiscogsApi {

    @GET("oauth/identity")
    suspend fun identity(): DiscogsIdentity

    @GET("users/{username}/collection/folders/0/releases")
    suspend fun collection(
        @Path("username") username: String,
        @Query("per_page") perPage: Int = 50,
        @Query("page") page: Int = 1,
    ): DiscogsCollection

    @GET("releases/{id}")
    suspend fun release(@Path("id") id: Long): DiscogsRelease
}
