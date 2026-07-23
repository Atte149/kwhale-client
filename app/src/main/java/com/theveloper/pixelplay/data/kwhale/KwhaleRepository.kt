package com.theveloper.pixelplay.data.kwhale

import android.content.Context
import android.content.SharedPreferences
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import com.theveloper.pixelplay.data.network.kwhale.KwhaleAcquireRequest
import com.theveloper.pixelplay.data.network.kwhale.KwhaleAcquireStatus
import com.theveloper.pixelplay.data.network.kwhale.KwhaleAlbumDetail
import com.theveloper.pixelplay.data.network.kwhale.KwhaleApiService
import com.theveloper.pixelplay.data.network.kwhale.KwhaleArtistDetail
import com.theveloper.pixelplay.data.network.kwhale.KwhaleEvent
import com.theveloper.pixelplay.data.network.kwhale.KwhaleLoginRequest
import com.theveloper.pixelplay.data.network.kwhale.KwhaleLyrics
import com.theveloper.pixelplay.data.network.kwhale.KwhaleResolveResponse
import com.theveloper.pixelplay.data.network.kwhale.KwhaleSearchResult
import com.theveloper.pixelplay.data.network.kwhale.KwhaleVibe
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for the KWhale API.
 *
 * Provides online search (ICM/Yandex/SoundCloud), acquire (download to library),
 * recommendations, lyrics fallback, playback events, and vibe data.
 *
 * Auth: Bearer token obtained via [login] using the same Subsonic credentials
 * as the Navidrome server. Token is stored in EncryptedSharedPreferences.
 */
@Singleton
class KwhaleRepository @Inject constructor(
    private val api: KwhaleApiService,
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "KwhaleRepo"
        const val PREFS_NAME = "kwhale_prefs_plain"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_TOKEN = "token"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"
        private const val ACQUIRE_POLL_INTERVAL_MS = 3000L
        private const val ACQUIRE_MAX_POLLS = 60
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _baseUrl = MutableStateFlow<String?>(null)
    val baseUrl: StateFlow<String?> = _baseUrl.asStateFlow()

    private val eventBuffer = mutableListOf<KwhaleEvent>()
    private val eventScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var flushJob: Job? = null
    private var lastHealthCheckMs: Long = 0
    private val healthCheckCacheMs = 5 * 60 * 1000L

    init {
        restoreCredentials()
    }

    // ─── Auth ──────────────────────────────────────────────────────────

    private fun restoreCredentials() {
        val url = prefs.getString(KEY_BASE_URL, null)
        val token = prefs.getString(KEY_TOKEN, null)
        if (!url.isNullOrBlank() && !token.isNullOrBlank()) {
            _baseUrl.value = url
            _isLoggedIn.value = true
            Timber.d("$TAG: Restored credentials for $url")
        }
    }

    val token: String?
        get() = prefs.getString(KEY_TOKEN, null)

    val serverUrl: String?
        get() = prefs.getString(KEY_BASE_URL, null)

    val username: String?
        get() = prefs.getString(KEY_USERNAME, null)

    val password: String?
        get() = prefs.getString(KEY_PASSWORD, null)

    suspend fun login(serverUrl: String, username: String, password: String): Result<String> {
        return try {
            val url = serverUrl.trimEnd('/')
            // Save base_url BEFORE the API call so the interceptor can rewrite the URL.
            // Without this, the login request goes to localhost:19000 and fails.
            prefs.edit().putString(KEY_BASE_URL, url).apply()
            val response = api.login(KwhaleLoginRequest(username, password))
            if (response.isSuccessful) {
                val token = response.body()?.token
                if (token != null) {
                    prefs.edit()
                        .putString(KEY_BASE_URL, url)
                        .putString(KEY_TOKEN, token)
                        .putString(KEY_USERNAME, username)
                        .putString(KEY_PASSWORD, password)
                        .apply()
                    _baseUrl.value = url
                    _isLoggedIn.value = true
                    Timber.d("$TAG: Login successful for $username@$url")
                    Result.success(token)
                } else {
                    prefs.edit().remove(KEY_BASE_URL).apply()
                    Result.failure(Exception("No token in response"))
                }
            } else {
                prefs.edit().remove(KEY_BASE_URL).apply()
                Result.failure(Exception("Login failed: HTTP ${response.code()}"))
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            prefs.edit().remove(KEY_BASE_URL).apply()
            throw e
        } catch (e: Exception) {
            prefs.edit().remove(KEY_BASE_URL).apply()
            Timber.e(e, "$TAG: Login failed")
            Result.failure(e)
        }
    }

    suspend fun ensureSession(): Boolean {
        val url = serverUrl ?: return false
        val user = username ?: return false
        val pass = password ?: return false
        if (_isLoggedIn.value && token != null) {
            val now = System.currentTimeMillis()
            if (now - lastHealthCheckMs < healthCheckCacheMs) {
                return true
            }
            return try {
                val ok = api.healthz().isSuccessful
                if (ok) {
                    lastHealthCheckMs = now
                    true
                } else {
                    val reOk = login(url, user, pass).isSuccess
                    if (!reOk) _isLoggedIn.value = false
                    reOk
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "$TAG: Health check failed, re-authenticating")
                val ok = login(url, user, pass).isSuccess
                if (!ok) _isLoggedIn.value = false
                ok
            }
        }
        return login(url, user, pass).isSuccess
    }

    fun logout() {
        prefs.edit().clear().apply()
        _baseUrl.value = null
        _isLoggedIn.value = false
        eventBuffer.clear()
        flushJob?.cancel()
    }

    // ─── Search ────────────────────────────────────────────────────────

    suspend fun searchOnline(
        query: String,
        limit: Int = 20,
        type: String = "all"
    ): Result<KwhaleSearchResult> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val response = api.search(query, limit, scope = "online", type = type)
            if (response.isSuccessful) {
                Result.success(response.body() ?: KwhaleSearchResult())
            } else {
                Result.failure(Exception("Search failed: HTTP ${response.code()}"))
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Online catalog ──────────────────────────────────────────────

    suspend fun getOnlineAlbum(provider: String, albumId: String): Result<KwhaleAlbumDetail> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val response = api.getOnlineAlbum(provider, albumId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: KwhaleAlbumDetail())
            } else {
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOnlineArtist(provider: String, artistId: String): Result<KwhaleArtistDetail> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val response = api.getOnlineArtist(provider, artistId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: KwhaleArtistDetail())
            } else {
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveStream(provider: String, trackId: String): Result<String> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val response = api.resolveStream(provider, trackId)
            if (response.isSuccessful) {
                val url = response.body()?.streamUrl
                if (url != null) Result.success(url)
                else Result.failure(Exception("No stream URL"))
            } else {
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Acquire (download) ──────────────────────────────────────────

    suspend fun acquire(
        provider: String,
        providerId: String,
        query: String? = null
    ): Result<String> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val response = api.acquire(
                KwhaleAcquireRequest(
                    query = query,
                    provider = provider,
                    providerId = providerId
                )
            )
            if (response.isSuccessful) {
                val taskId = response.body()?.taskId
                if (taskId != null) Result.success(taskId)
                else Result.failure(Exception("No task ID"))
            } else {
                Result.failure(Exception("Acquire failed: HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAcquireStatus(taskId: String): Result<KwhaleAcquireStatus> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val response = api.getAcquireStatus(taskId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: KwhaleAcquireStatus())
            } else {
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Poll acquire status until done/failed or timeout.
     * Returns the final status.
     */
    suspend fun pollAcquireStatus(
        taskId: String,
        onProgress: ((KwhaleAcquireStatus) -> Unit)? = null
    ): KwhaleAcquireStatus {
        repeat(ACQUIRE_MAX_POLLS) {
            delay(ACQUIRE_POLL_INTERVAL_MS)
            val result = getAcquireStatus(taskId)
            if (result.isSuccess) {
                val status = result.getOrThrow()
                onProgress?.invoke(status)
                when (status.status) {
                    "done" -> return status
                    "failed", "cancelled" -> return status
                }
            }
        }
        return KwhaleAcquireStatus(id = taskId, status = "timeout")
    }

    // ─── Recommendations ───────────────────────────────────────────────

    suspend fun getRecommendations(
        type: String = "hybrid",
        genre: String? = null,
        limit: Int = 30
    ): Result<List<Map<String, Any>>> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val response = api.getRecommendations(type, genre, limit)
            if (response.isSuccessful) {
                Result.success(response.body()?.tracks ?: emptyList())
            } else {
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun promptRecommendations(prompt: String): Result<List<Map<String, Any>>> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val response = api.promptRecommendations(mapOf("prompt" to prompt))
            if (response.isSuccessful) {
                Result.success(response.body()?.tracks ?: emptyList())
            } else {
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Lyrics ────────────────────────────────────────────────────────

    suspend fun getLyrics(navidromeId: String): Result<KwhaleLyrics> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val response = api.getLyrics(navidromeId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: KwhaleLyrics())
            } else {
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOnlineLyrics(provider: String, trackId: String): Result<KwhaleLyrics> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val response = api.getOnlineLyrics(provider, trackId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: KwhaleLyrics())
            } else {
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Vibe ──────────────────────────────────────────────────────────

    suspend fun getVibe(navidromeId: String): Result<KwhaleVibe> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val response = api.getVibe(navidromeId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: KwhaleVibe())
            } else {
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadTrack(filePath: String): Result<String> {
        if (!ensureSession()) return Result.failure(Exception("Not authenticated"))
        return try {
            val file = java.io.File(filePath)
            val requestBody = okhttp3.RequestBody.create(
                "audio/*".toMediaTypeOrNull(),
                file
            )
            val part = okhttp3.MultipartBody.Part.createFormData(
                "file", file.name, requestBody
            )
            val response = api.uploadTrack(part)
            if (response.isSuccessful) {
                Result.success(file.name)
            } else {
                Result.failure(Exception("Upload failed: HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Events ────────────────────────────────────────────────────────

    fun logEvent(event: KwhaleEvent) {
        synchronized(eventBuffer) {
            eventBuffer.add(event)
        }
        scheduleFlush()
    }

    private fun scheduleFlush() {
        if (flushJob?.isActive == true) return
        flushJob = eventScope.launch {
            delay(30_000) // 30s batch
            flushEvents()
        }
    }

    suspend fun flushEvents() {
        val events: List<KwhaleEvent>
        synchronized(eventBuffer) {
            events = eventBuffer.toList()
            eventBuffer.clear()
        }
        if (events.isEmpty()) return
        if (!ensureSession()) return
        try {
            api.sendEvents(events)
            Timber.d("$TAG: Flushed ${events.size} events")
        } catch (e: Exception) {
            Timber.w(e, "$TAG: Failed to flush events")
            synchronized(eventBuffer) {
                eventBuffer.addAll(0, events)
            }
        }
    }
}
