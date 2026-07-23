package com.theveloper.pixelplay.data.network.kwhale

import retrofit2.Response
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface KwhaleApiService {

    // ── Auth ──────────────────────────────────────────────────────────

    @POST("api/auth/login")
    suspend fun login(@Body body: KwhaleLoginRequest): Response<KwhaleLoginResponse>

    @GET("healthz")
    suspend fun healthz(): Response<Unit>

    // ── Search ────────────────────────────────────────────────────────

    @GET("api/search")
    suspend fun search(
        @Query("q") query: String,
        @Query("limit") limit: Int = 20,
        @Query("scope") scope: String = "online",
        @Query("type") type: String = "all"
    ): Response<KwhaleSearchResult>

    // ── Online catalog ────────────────────────────────────────────────

    @GET("api/online/album/{provider}/{albumId}")
    suspend fun getOnlineAlbum(
        @Path("provider") provider: String,
        @Path("albumId") albumId: String
    ): Response<KwhaleAlbumDetail>

    @GET("api/online/artist/{provider}/{artistId}")
    suspend fun getOnlineArtist(
        @Path("provider") provider: String,
        @Path("artistId") artistId: String
    ): Response<KwhaleArtistDetail>

    @GET("api/online/resolve/{provider}/{trackId}")
    suspend fun resolveStream(
        @Path("provider") provider: String,
        @Path("trackId") trackId: String
    ): Response<KwhaleResolveResponse>

    // ── Acquire (download to library) ────────────────────────────────

    @POST("api/discover/acquire")
    suspend fun acquire(@Body body: KwhaleAcquireRequest): Response<KwhaleAcquireResponse>

    @GET("api/discover/acquire/{taskId}")
    suspend fun getAcquireStatus(@Path("taskId") taskId: String): Response<KwhaleAcquireStatus>

    // ── Recommendations ───────────────────────────────────────────────

    @GET("api/recs")
    suspend fun getRecommendations(
        @Query("type") type: String = "hybrid",
        @Query("genre") genre: String? = null,
        @Query("limit") limit: Int = 30
    ): Response<KwhaleRecsResponse>

    @POST("api/recs/prompt")
    suspend fun promptRecommendations(@Body body: Map<String, String>): Response<KwhaleRecsResponse>

    // ── Events ────────────────────────────────────────────────────────

    @POST("api/events")
    suspend fun sendEvents(@Body events: List<KwhaleEvent>): Response<Unit>

    // ── Lyrics ────────────────────────────────────────────────────────

    @GET("api/lyrics/{navidromeId}")
    suspend fun getLyrics(@Path("navidromeId") navidromeId: String): Response<KwhaleLyrics>

    @GET("api/online/lyrics/{provider}/{trackId}")
    suspend fun getOnlineLyrics(
        @Path("provider") provider: String,
        @Path("trackId") trackId: String
    ): Response<KwhaleLyrics>

    // ── Vibe ──────────────────────────────────────────────────────────

    @GET("api/vibe/{navidromeId}")
    suspend fun getVibe(@Path("navidromeId") navidromeId: String): Response<KwhaleVibe>

    @Multipart
    @POST("api/library/upload")
    suspend fun uploadTrack(@Part file: MultipartBody.Part): Response<Map<String, Any>>
}
