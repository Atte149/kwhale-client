package com.theveloper.pixelplay.presentation.kwhale

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theveloper.pixelplay.data.kwhale.KwhaleRepository
import com.theveloper.pixelplay.data.network.kwhale.KwhaleArtistDetail
import com.theveloper.pixelplay.presentation.components.SmartImage
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class OnlineArtistViewModel @Inject constructor(
    private val kwhaleRepository: KwhaleRepository
) : ViewModel() {
    private val _artist = MutableStateFlow<KwhaleArtistDetail?>(null)
    val artist = _artist.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun load(provider: String, artistId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            val result = withContext(Dispatchers.IO) {
                kwhaleRepository.getOnlineArtist(provider, artistId)
            }
            if (result.isSuccess) {
                _artist.value = result.getOrThrow()
            } else {
                _error.value = result.exceptionOrNull()?.message ?: "Failed to load artist"
            }
            _isLoading.value = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineArtistScreen(
    provider: String,
    artistId: String,
    onBack: () -> Unit,
    playerViewModel: PlayerViewModel = hiltViewModel(),
    artistViewModel: OnlineArtistViewModel = hiltViewModel()
) {
    LaunchedEffect(provider, artistId) {
        artistViewModel.load(provider, artistId)
    }

    val artist by artistViewModel.artist.collectAsStateWithLifecycle()
    val isLoading by artistViewModel.isLoading.collectAsStateWithLifecycle()
    val error by artistViewModel.error.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(artist?.name ?: "Онлайн артист") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val acquireStatuses by playerViewModel.onlineAcquireStatuses.collectAsStateWithLifecycle()
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            error != null -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = { artistViewModel.load(provider, artistId) }) {
                        Text("Повторить")
                    }
                }
            }
            artist != null -> {
                val a = artist!!
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 200.dp)
                ) {
                    // Header
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(160.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                if (!a.coverUrl.isNullOrBlank()) {
                                    SmartImage(
                                        model = a.coverUrl,
                                        contentDescription = a.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = a.name,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            SourceBadge(provider = provider)
                        }
                    }

                    // Top tracks
                    if (a.topTracks.isNotEmpty()) {
                        item {
                            Text(
                                "Популярные треки",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        itemsIndexed(a.topTracks) { _, track ->
                            OnlineTrackTile(
                                track = track,
                                status = acquireStatuses["${track.provider}:${track.providerId}"],
                                onPlayClick = { playerViewModel.playOnlineTrack(track) },
                                onDownloadClick = { playerViewModel.acquireOnlineTrack(track) }
                            )
                        }
                    }

                    // Albums
                    if (a.albums.isNotEmpty()) {
                        item {
                            Text(
                                "Альбомы",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        items(a.albums) { album ->
                            OnlineAlbumTile(
                                album = album,
                                onClick = {
                                    // Navigate to online album detail
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}