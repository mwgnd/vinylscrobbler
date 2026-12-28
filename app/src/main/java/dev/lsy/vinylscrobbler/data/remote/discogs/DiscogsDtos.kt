package dev.lsy.vinylscrobbler.data.remote.discogs

import com.google.gson.annotations.SerializedName

data class DiscogsIdentity(val username: String = "")

data class DiscogsCollection(
    val releases: List<DiscogsCollectionItem> = emptyList(),
    val pagination: DiscogsPagination? = null,
)

data class DiscogsPagination(val pages: Int = 1, val page: Int = 1, val items: Int = 0)

data class DiscogsCollectionItem(
    val id: Long = 0,
    @SerializedName("basic_information") val basicInformation: DiscogsBasicInfo = DiscogsBasicInfo(),
)

data class DiscogsBasicInfo(
    val title: String = "",
    @SerializedName("cover_image") val coverImage: String? = null,
    val formats: List<DiscogsFormat> = emptyList(),
    val labels: List<DiscogsLabel> = emptyList(),
    val artists: List<DiscogsArtist> = emptyList(),
    val year: Int? = null,
)

data class DiscogsFormat(
    val name: String? = null,
    val descriptions: List<String> = emptyList(),
)

data class DiscogsLabel(val name: String? = null, val catno: String? = null)

data class DiscogsArtist(val name: String? = null)

data class DiscogsRelease(
    val id: Long = 0,
    val title: String = "",
    val tracklist: List<DiscogsTrack> = emptyList(),
    val artists: List<DiscogsArtist> = emptyList(),
    val images: List<DiscogsImage> = emptyList(),
)

data class DiscogsImage(val uri: String? = null)

data class DiscogsSearchResponse(val results: List<DiscogsSearchResult> = emptyList())

data class DiscogsSearchResult(
    val id: Long = 0,
    /** Artist and title in one line: "Miles Davis - Kind Of Blue". */
    val title: String = "",
    /** The album this pressing belongs to; 0 or absent when there is none. */
    @SerializedName("master_id") val masterId: Long? = null,
    @SerializedName("cover_image") val coverImage: String? = null,
)

data class DiscogsTrack(
    val position: String? = null,
    val title: String? = null,
    @SerializedName("type_") val type: String? = null,
    // Null when Discogs names none, so a part can fall back to the artists of its group.
    val artists: List<DiscogsArtist>? = null,
    @SerializedName("sub_tracks") val subTracks: List<DiscogsTrack>? = null,
)
