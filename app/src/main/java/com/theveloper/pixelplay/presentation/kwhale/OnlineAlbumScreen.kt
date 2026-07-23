package com.theveloper.pixelplay.presentation.kwhale

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theveloper.pixelplay.data.kwhale.KwhaleRepository
import com.theveloper.pixelplay.data.network.kwhale.KwhaleAlbumDetail
import com.theveloper.pixelplay.data.network.kwhale.KwhaleTrack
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
class OnlineAlbumViewModel @Inject constructor(
    private val kwhaleRepository: KwhaleRepository
) : ViewModel() {
    private val _album = MutableStateFlow<KwhaleAlbumDetail?>(null)
    val album = _album.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun load(provider: String, albumId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            val result = withContext(Dispatchers.IO) {
                kwhaleRepository.getOnlineAlbum(provider, albumId)
            }
            if (result.isSuccess) {
                _album.value = result.getOrThrow()
            } else {
                _error.value = result.exceptionOrNull()?.message ?: "Failed to load album"
            }
            _isLoading.value = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineAlbumScreen(
    provider: String,
    albumId: String,
    onBack: () -> Unit,
    playerViewModel: PlayerViewModel = hiltViewModel(),
    albumViewModel: OnlineAlbumViewModel = hiltViewModel()
) {
    LaunchedEffect(provider, albumId) {
        albumViewModel.load(provider, albumId)
    }

    val album by albumViewModel.album.collectAsStateWithLifecycle()
    val isLoading by albumViewModel.isLoading.collectAsStateWithLifecycle()
    val error by albumViewModel.error.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(album?.title ?: "Онлайн альбом") },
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
                    FilledTonalButton(onClick = { albumViewModel.load(provider, albumId) }) {
                        Text("Повторить")
                    }
                }
            }
            album != null -> {
                val a = album!!
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 200.dp)
                ) {
                    item {
                        // Header
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Cover art
                            Box(
                                modifier = Modifier
                                    .size(200.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .align(Alignment.CenterHorizontally)
                            ) {
                                if (!a.coverUrl.isNullOrBlank()) {
                                    SmartImage(
                                        model = a.coverUrl,
                                        contentDescription = a.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = a.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SourceBadge(provider = provider)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = a.artist + (a.year?.let { " · $it" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            // Download all button
                            val scope = rememberCoroutineScope()
                            var isAcquiring by remember { mutableStateOf(false) }
                            FilledTonalButton(
                                onClick = {
                                    isAcquiring = true
                                    a.tracks.filter { !it.inLibrary }.forEach { track ->
                                        playerViewModel.acquireOnlineTrack(track)
                                    }
                                    isAcquiring = false
                                },
                                enabled = !isAcquiring && a.tracks.any { !it.inLibrary }
                            ) {
                                if (isAcquiring) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null)
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("Скачать альбом")
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${a.tracks.size} треков",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    itemsIndexed(a.tracks) { index, track ->
                        OnlineTrackTile(
                            track = track,
                            status = acquireStatuses["${track.provider}:${track.providerId}"],
                            onPlayClick = { playerViewModel.playOnlineTrack(track) },
                            onDownloadClick = { playerViewModel.acquireOnlineTrack(track) }
                        )
                    }
                }
            }
        }
    }
}