package com.theveloper.pixelplay.presentation.kwhale

import com.theveloper.pixelplay.data.kwhale.KwhaleRepository
import com.theveloper.pixelplay.data.network.kwhale.KwhaleTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tracks acquire (download) task statuses per track.
 *
 * Key: "${provider}:${providerId}" → status string
 * Statuses: "queued", "downloading", "done", "failed", "cancelled", "timeout"
 */
@Singleton
class KwhaleAcquireStateHolder @Inject constructor(
    private val kwhaleRepository: KwhaleRepository
) {
    val repository get() = kwhaleRepository
    private val _statuses = MutableStateFlow<Map<String, String>>(emptyMap())
    val statuses = _statuses.asStateFlow()

    private var scope: CoroutineScope? = null
    private val jobs = mutableMapOf<String, Job>()

    fun initialize(scope: CoroutineScope) {
        this.scope = scope
    }

    fun status(provider: String, providerId: String): String? {
        val key = "$provider:$providerId"
        return _statuses.value[key]
    }

    fun acquireTrack(track: KwhaleTrack) {
        val key = "${track.provider}:${track.providerId}"
        if (_statuses.value[key] == "queued" || _statuses.value[key] == "downloading") return

        updateStatus(key, "queued")

        jobs[key] = scope?.launch {
            val query = "${track.artist} ${track.title}"
            val result = kwhaleRepository.acquire(track.provider, track.providerId, query)
            if (result.isFailure) {
                updateStatus(key, "failed")
                Timber.w("Acquire failed for ${track.title}: ${result.exceptionOrNull()}")
                jobs.remove(key)
                return@launch
            }

            val taskId = result.getOrThrow()
            updateStatus(key, "downloading:0")

            val finalStatus = kwhaleRepository.pollAcquireStatus(taskId) { status ->
                val pct = status.progressPct ?: 0
                if (status.status == "running" || status.status == "downloading") {
                    updateStatus(key, "downloading:$pct")
                }
            }

            when (finalStatus.status) {
                "done" -> updateStatus(key, "done")
                "failed", "cancelled" -> updateStatus(key, "failed")
                else -> updateStatus(key, "failed")
            }
            jobs.remove(key)
        } ?: return
    }

    suspend fun resolveStream(provider: String, providerId: String): String? {
        val result = kwhaleRepository.resolveStream(provider, providerId)
        return result.getOrNull()
    }

    suspend fun playOnlineTrack(track: KwhaleTrack): String? {
        if (track.inLibrary && !track.navidromeId.isNullOrBlank()) {
            return "navidrome://${track.navidromeId}"
        }
        return resolveStream(track.provider, track.providerId)
    }

    private fun updateStatus(key: String, status: String) {
        _statuses.value = _statuses.value + (key to status)
    }

    fun onCleared() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        scope = null
    }
}
