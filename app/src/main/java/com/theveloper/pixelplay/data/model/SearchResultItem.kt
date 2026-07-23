package com.theveloper.pixelplay.data.model

import androidx.compose.runtime.Immutable

@Immutable
sealed interface SearchResultItem {
    data class SongItem(val song: Song) : SearchResultItem
    data class AlbumItem(val album: Album) : SearchResultItem
    data class ArtistItem(val artist: Artist) : SearchResultItem
    data class PlaylistItem(val playlist: Playlist) : SearchResultItem
    data class OnlineTrackItem(val track: com.theveloper.pixelplay.data.network.kwhale.KwhaleTrack) : SearchResultItem
    data class OnlineAlbumItem(val album: com.theveloper.pixelplay.data.network.kwhale.KwhaleAlbum) : SearchResultItem
    data class OnlineArtistItem(val artist: com.theveloper.pixelplay.data.network.kwhale.KwhaleArtist) : SearchResultItem
}
