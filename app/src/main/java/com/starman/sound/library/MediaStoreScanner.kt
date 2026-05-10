package com.starman.sound.library

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.starman.sound.library.db.TrackEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaStoreScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {

    data class ScanResult(
        val tracks: List<TrackEntity>,
        val genreByTrackId: Map<Long, String>,
        val albumArtByAlbumId: Map<Long, String>
    )

    fun scan(): ScanResult {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.IS_MUSIC
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} = 1"

        val tracks = mutableListOf<TrackEntity>()
        val albumIds = mutableSetOf<Long>()

        context.contentResolver.query(collection, projection, selection, null, null)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val yearCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val trackCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val dateAddedCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val dateModCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val albumId = c.getLong(albumIdCol)
                albumIds += albumId
                tracks += TrackEntity(
                    id = id,
                    title = c.getString(titleCol) ?: "Unknown title",
                    artist = c.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Unknown artist",
                    album = c.getString(albumCol)?.takeIf { it.isNotBlank() } ?: "Unknown album",
                    genre = null,
                    durationMs = c.getLong(durationCol),
                    year = c.getInt(yearCol).takeIf { it > 0 },
                    trackNumber = c.getInt(trackCol).takeIf { it > 0 },
                    dateAddedSec = c.getLong(dateAddedCol),
                    dateModifiedSec = c.getLong(dateModCol),
                    albumId = albumId
                )
            }
        }

        val genreByTrack = mutableMapOf<Long, String>()
        val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
        context.contentResolver.query(
            genresUri,
            arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
            null, null, null
        )?.use { gc ->
            val gIdCol = gc.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
            val gNameCol = gc.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
            while (gc.moveToNext()) {
                val genreId = gc.getLong(gIdCol)
                val genreName = gc.getString(gNameCol)?.takeIf { it.isNotBlank() } ?: continue
                val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                context.contentResolver.query(
                    membersUri,
                    arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                    null, null, null
                )?.use { mc ->
                    val mIdCol = mc.getColumnIndexOrThrow(MediaStore.Audio.Genres.Members.AUDIO_ID)
                    while (mc.moveToNext()) genreByTrack[mc.getLong(mIdCol)] = genreName
                }
            }
        }

        val tracksWithGenres = tracks.map { it.copy(genre = genreByTrack[it.id]) }

        val albumArt = albumIds.associateWith { albumId ->
            ContentUris.withAppendedId(
                Uri.parse("content://media/external/audio/albumart"),
                albumId
            ).toString()
        }

        return ScanResult(tracksWithGenres, genreByTrack, albumArt)
    }
}
