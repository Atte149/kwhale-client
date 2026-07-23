package com.theveloper.pixelplay.data.media

import com.theveloper.pixelplay.data.database.TagOverrideDao
import com.theveloper.pixelplay.data.database.TagOverrideEntity
import com.theveloper.pixelplay.data.model.ArtistRef
import com.theveloper.pixelplay.data.model.Song

object TagOverrideResolver {

    suspend fun applyOverride(song: Song, dao: TagOverrideDao): Song {
        val override = dao.getOverride(song.id) ?: return song
        return song.copy(
            title = override.title ?: song.title,
            artist = override.artist ?: song.artist,
            album = override.album ?: song.album,
            albumArtist = override.albumArtist ?: song.albumArtist,
            genre = override.genre ?: song.genre,
            year = override.year?.toIntOrNull() ?: song.year,
            trackNumber = override.trackNumber ?: song.trackNumber,
            artists = if (override.artist != null) {
                val names = override.artist.split(", ", "; ", " & ", " feat. ", " ft. ")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (names.size > 1) {
                    names.mapIndexed { i, name -> ArtistRef(id = name.hashCode().toLong(), name = name, isPrimary = i == 0) }
                } else song.artists
            } else song.artists
        )
    }

    suspend fun applyOverrides(songs: List<Song>, dao: TagOverrideDao): List<Song> {
        return songs.map { applyOverride(it, dao) }
    }

    suspend fun saveOverride(song: Song, dao: TagOverrideDao) {
        dao.upsertOverride(
            TagOverrideEntity(
                songId = song.id,
                title = song.title,
                artist = song.displayArtist,
                album = song.album,
                albumArtist = song.albumArtist,
                genre = song.genre,
                year = song.year.toString(),
                trackNumber = song.trackNumber
            )
        )
    }

    suspend fun deleteOverride(songId: String, dao: TagOverrideDao) {
        dao.deleteOverride(songId)
    }

    suspend fun hasOverride(songId: String, dao: TagOverrideDao): Boolean {
        return dao.getOverride(songId) != null
    }
}