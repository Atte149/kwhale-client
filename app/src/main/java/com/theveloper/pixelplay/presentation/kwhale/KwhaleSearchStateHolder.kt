package com.theveloper.pixelplay.presentation.kwhale

import com.theveloper.pixelplay.data.kwhale.KwhaleRepository
import com.theveloper.pixelplay.data.model.SearchResultItem
import com.theveloper.pixelplay.data.network.kwhale.KwhaleSearchResult
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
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
 * Manages online search state via the KWhale API.
 *
 * Searches across ICM, Yandex, and SoundCloud providers in parallel
 * and merges results into [SearchResultItem] online variants.
 */
@Singleton
class KwhaleSearchStateHolder @Inject constructor(
    private val kwhaleRepository: KwhaleRepository
) {
    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
    }

    private val _onlineResults = MutableStateFlow<ImmutableList<SearchResultItem>>(persistentListOf())
    val onlineResults = _onlineResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching = _isSearching.asStateFlow()

    private var scope: CoroutineScope? = null
    private var searchJob: Job? = null

    fun initialize(scope: CoroutineScope) {
        this.scope = scope
    }

    fun performSearch(query: String) {
        val normalized = query.trim()
        searchJob?.cancel()
        if (normalized.isBlank()) {
            _onlineResults.value = persistentListOf()
            _isSearching.value = false
            return
        }

        searchJob = scope?.launch {
            delay(SEARCH_DEBOUNCE_MS)
            if (!kwhaleRepository.isLoggedIn.value) {
                Timber.w("KwhaleSearch: skipped — not logged in")
                _onlineResults.value = persistentListOf()
                _isSearching.value = false
                return@launch
            }

            _isSearching.value = true
            try {
                val result = kwhaleRepository.searchOnline(normalized, limit = 20, type = "all")
                if (result.isSuccess) {
                    val search = result.getOrThrow()
                    Timber.d("KwhaleSearch: ${search.tracks.size} tracks, ${search.albums.size} albums, ${search.artists.size} artists")
                    _onlineResults.value = toSearchItems(search).toImmutableList()
                } else {
                    Timber.w("KwhaleSearch failed: ${result.exceptionOrNull()?.message}")
                    _onlineResults.value = persistentListOf()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "KwhaleSearch error")
                _onlineResults.value = persistentListOf()
            } finally {
                _isSearching.value = false
            }
        }
    }

    private fun toSearchItems(result: KwhaleSearchResult): List<SearchResultItem> {
        val items = mutableListOf<SearchResultItem>()
        result.tracks
            .filter { (it.providerId ?: "").isNotEmpty() && it.source != "library" }
            .forEach { items.add(SearchResultItem.OnlineTrackItem(it)) }
        if (result.tracks.isNotEmpty() && items.count { it is SearchResultItem.OnlineTrackItem } == 0) {
            Timber.w("KwhaleSearch: ${result.tracks.size} tracks but all filtered out (missing provider_id?)")
        }
        result.albums
            .filter { (it.albumId ?: "").isNotEmpty() && it.source != "library" }
            .forEach { items.add(SearchResultItem.OnlineAlbumItem(it)) }
        result.artists
            .filter { (it.artistId ?: "").isNotEmpty() && it.source != "library" }
            .forEach { items.add(SearchResultItem.OnlineArtistItem(it)) }
        return items
    }

    fun onCleared() {
        searchJob?.cancel()
        scope = null
    }
}
