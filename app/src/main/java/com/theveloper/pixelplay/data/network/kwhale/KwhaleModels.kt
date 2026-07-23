package com.theveloper.pixelplay.data.network.kwhale

import com.google.gson.annotations.SerializedName

data class KwhaleTrack(
    @SerializedName("source") val source: String = "",
    @SerializedName("provider") val provider: String = "",
    @SerializedName("provider_id") val providerId: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("artist") val artist: String = "",
    @SerializedName("album") val album: String? = null,
    @SerializedName("album_id") val albumId: String? = null,
    @SerializedName("coverUrl") val coverUrl: String? = null,
    @SerializedName("explicit") val explicit: Boolean = false,
    @SerializedName("in_library") val inLibrary: Boolean = false,
    @SerializedName("navidrome_id") val navidromeId: String? = null,
    @SerializedName("sources") val sources: List<String> = emptyList()
)

data class KwhaleAlbum(
    @SerializedName("source") val source: String = "",
    @SerializedName("album_id") val albumId: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("artist") val artist: String = "",
    @SerializedName("coverUrl") val coverUrl: String? = null,
    @SerializedName("year") val year: Int? = null
)

data class KwhaleArtist(
    @SerializedName("source") val source: String = "",
    @SerializedName("artist_id") val artistId: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("coverUrl") val coverUrl: String? = null
)

data class KwhaleSearchResult(
    @SerializedName("songs") val tracks: List<KwhaleTrack> = emptyList(),
    @SerializedName("albums") val albums: List<KwhaleAlbum> = emptyList(),
    @SerializedName("artists") val artists: List<KwhaleArtist> = emptyList()
) {
    val isEmpty: Boolean get() = tracks.isEmpty() && albums.isEmpty() && artists.isEmpty()
}

data class KwhaleAlbumDetail(
    @SerializedName("album_id") val albumId: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("artist") val artist: String = "",
    @SerializedName("artist_id") val artistId: String? = null,
    @SerializedName("coverUrl") val coverUrl: String? = null,
    @SerializedName("year") val year: Int? = null,
    @SerializedName("tracks") val tracks: List<KwhaleTrack> = emptyList()
)

data class KwhaleArtistDetail(
    @SerializedName("artist_id") val artistId: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("coverUrl") val coverUrl: String? = null,
    @SerializedName("topTracks") val topTracks: List<KwhaleTrack> = emptyList(),
    @SerializedName("albums") val albums: List<KwhaleAlbum> = emptyList(),
    @SerializedName("similarArtists") val similarArtists: List<KwhaleArtist> = emptyList()
)

data class KwhaleLyrics(
    @SerializedName("format") val format: String = "text",
    @SerializedName("synced") val synced: Boolean = false,
    @SerializedName("lyrics") val lyrics: String = ""
)

data class KwhaleVibe(
    @SerializedName("bpm") val bpm: Double? = null,
    @SerializedName("energy") val energy: Double? = null,
    @SerializedName("valence") val valence: Double? = null
)

data class KwhaleAcquireResponse(
    @SerializedName("task_id") val taskId: String? = null,
    @SerializedName("status") val status: String = "queued"
)

data class KwhaleAcquireStatus(
    @SerializedName("id") val id: String = "",
    @SerializedName("status") val status: String = "",
    @SerializedName("error") val error: String? = null,
    @SerializedName("progress_pct") val progressPct: Int? = null
)

data class KwhaleResolveResponse(
    @SerializedName("stream_url") val streamUrl: String? = null
)

data class KwhaleLoginRequest(
    @SerializedName("username") val username: String,
    @SerializedName("password") val password: String
)

data class KwhaleLoginResponse(
    @SerializedName("token") val token: String? = null
)

data class KwhaleAcquireRequest(
    @SerializedName("query") val query: String? = null,
    @SerializedName("provider") val provider: String? = null,
    @SerializedName("provider_id") val providerId: String? = null
)

data class KwhaleRecsResponse(
    @SerializedName("tracks") val tracks: List<Map<String, Any>> = emptyList(),
    @SerializedName("type") val type: String? = null,
    @SerializedName("message") val message: String? = null
)

data class KwhaleEvent(
    @SerializedName("navidrome_id") val navidromeId: String,
    @SerializedName("event_type") val eventType: String,
    @SerializedName("position_sec") val positionSec: Double = 0.0,
    @SerializedName("duration_sec") val durationSec: Double = 0.0,
    @SerializedName("completion_pct") val completionPct: Double = 0.0,
    @SerializedName("skipped") val skipped: Boolean = false,
    @SerializedName("seek_count") val seekCount: Int = 0,
    @SerializedName("source") val source: String = "navidrome",
    @SerializedName("context") val context: Map<String, String> = emptyMap()
)
