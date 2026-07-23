package com.theveloper.pixelplay.presentation.kwhale

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.theveloper.pixelplay.data.model.SearchResultItem
import com.theveloper.pixelplay.data.network.kwhale.KwhaleTrack
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import kotlinx.collections.immutable.ImmutableList

/**
 * Online search results section — displayed below local search results.
 *
 * Shows tracks, albums, and artists from ICM/Yandex/SoundCloud providers
 * with source badges and download buttons.
 */
@Composable
fun OnlineSearchResultsSection(
    results: ImmutableList<SearchResultItem>,
    playerViewModel: PlayerViewModel,
    navController: NavHostController
) {
    val tracks = results.filterIsInstance<SearchResultItem.OnlineTrackItem>()
    val albums = results.filterIsInstance<SearchResultItem.OnlineAlbumItem>()
    val artists = results.filterIsInstance<SearchResultItem.OnlineArtistItem>()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 200.dp)
    ) {
        if (tracks.isNotEmpty()) {
            item(key = "online_tracks_header") {
                OnlineSectionHeader("Online Tracks")
            }
            items(items = tracks, key = { "online_track_${it.track.provider}_${it.track.providerId}" }) { item ->
                OnlineTrackTile(
                    track = item.track,
                    status = playerViewModel.getOnlineAcquireStatus(item.track.provider, item.track.providerId),
                    onPlayClick = {
                        // Resolve stream and play
                        playerViewModel.playOnlineTrack(item.track)
                    },
                    onDownloadClick = {
                        playerViewModel.acquireOnlineTrack(item.track)
                    }
                )
            }
        }

        if (albums.isNotEmpty()) {
            item(key = "online_albums_header") {
                OnlineSectionHeader("Online Albums")
            }
            items(items = albums, key = { "online_album_${it.album.source}_${it.album.albumId}" }) { item ->
                OnlineAlbumTile(
                    album = item.album,
                    onClick = {
                        navController.navigate("online_album/${item.album.source}/${item.album.albumId}")
                    }
                )
            }
        }

        if (artists.isNotEmpty()) {
            item(key = "online_artists_header") {
                OnlineSectionHeader("Online Artists")
            }
            items(items = artists, key = { "online_artist_${it.artist.source}_${it.artist.artistId}" }) { item ->
                OnlineArtistTile(
                    artist = item.artist,
                    onClick = {
                        navController.navigate("online_artist/${item.artist.source}/${item.artist.artistId}")
                    }
                )
            }
        }
    }
}

@Composable
private fun OnlineSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}