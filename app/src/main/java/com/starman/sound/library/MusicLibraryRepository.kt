package com.starman.sound.library

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.starman.sound.library.db.StarmanDatabase
import com.starman.sound.library.db.TrackEntity
import com.starman.sound.library.models.Album
import com.starman.sound.library.models.Artist
import com.starman.sound.library.models.Genre
import com.starman.sound.library.models.SortMode
import com.starman.sound.library.models.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Singleton
class MusicLibraryRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanner: MediaStoreScanner,
    db: StarmanDatabase
) {
    private val dao = db.trackDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _scanState = MutableStateFlow<ScanState>(ScanState.Idle)
    val scanState: StateFlow<ScanState> = _scanState

    private val _searchQuery = MutableStateFlow("")
    private val _sort = MutableStateFlow(SortMode.Alphabetical)
    private val _filterArtist = MutableStateFlow<String?>(null)
    private val _filterGenre = MutableStateFlow<String?>(null)
    private val _filterAlbum = MutableStateFlow<String?>(null)

    fun setSort(mode: SortMode) { _sort.value = mode }
    fun setSearch(q: String) { _searchQuery.value = q }
    fun setArtistFilter(name: String?) { _filterArtist.value = name }
    fun setGenreFilter(name: String?) { _filterGenre.value = name }
    fun setAlbumFilter(name: String?) { _filterAlbum.value = name }

    val tracks: Flow<List<Track>> = combine(
        dao.observeAll(),
        _searchQuery, _sort, _filterArtist, _filterGenre, _filterAlbum
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val list = values[0] as List<TrackEntity>
        val query = (values[1] as String).trim().lowercase()
        val sort = values[2] as SortMode
        val artistFilter = values[3] as String?
        val genreFilter = values[4] as String?
        val albumFilter = values[5] as String?

        list.asSequence()
            .filter { e ->
                (artistFilter == null || e.artist == artistFilter) &&
                    (genreFilter == null || e.genre == genreFilter) &&
                    (albumFilter == null || e.album == albumFilter) &&
                    (query.isEmpty() ||
                        e.title.lowercase().contains(query) ||
                        e.artist.lowercase().contains(query) ||
                        e.album.lowercase().contains(query))
            }
            .map { it.toTrack() }
            .toList()
            .let { sortTracks(it, sort) }
    }

    val albums: Flow<List<Album>> = dao.observeAll().map { list ->
        list.groupBy { it.albumId }.map { (albumId, items) ->
            val first = items.first()
            Album(
                id = albumId,
                title = first.album,
                artist = items.map { it.artist }.distinct().firstOrNull() ?: "Various",
                trackCount = items.size,
                artUri = albumArtUri(albumId)
            )
        }.sortedBy { it.title.lowercase() }
    }

    val artists: Flow<List<Artist>> = dao.observeAll().map { list ->
        list.groupBy { it.artist }.map { (name, items) ->
            Artist(
                name = name,
                trackCount = items.size,
                albumCount = items.map { it.albumId }.distinct().size
            )
        }.sortedBy { it.name.lowercase() }
    }

    val genres: Flow<List<Genre>> = dao.observeAll().map { list ->
        list.mapNotNull { it.genre }
            .groupingBy { it }.eachCount()
            .map { (name, count) -> Genre(name, count) }
            .sortedBy { it.name.lowercase() }
    }

    fun startScanIfNeeded(force: Boolean = false) {
        scope.launch {
            if (!force && dao.count() > 0) {
                _scanState.value = ScanState.Idle
                rescanInBackground()
                return@launch
            }
            performScan()
        }
    }

    private fun rescanInBackground() {
        scope.launch { performScan(silent = true) }
    }

    private suspend fun performScan(silent: Boolean = false) {
        if (!silent) _scanState.value = ScanState.Scanning
        try {
            val result = withContext(Dispatchers.IO) { scanner.scan() }
            dao.replaceAll(result.tracks)
            _scanState.value = ScanState.Idle
        } catch (t: Throwable) {
            _scanState.value = ScanState.Error(t.message ?: "Unknown error")
        }
    }

    private val observerHandler = Handler(Looper.getMainLooper())
    private val observer = object : android.database.ContentObserver(observerHandler) {
        override fun onChange(selfChange: Boolean) { rescanInBackground() }
    }

    fun registerObserver() {
        context.contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer
        )
    }

    fun unregisterObserver() { context.contentResolver.unregisterContentObserver(observer) }

    private fun TrackEntity.toTrack(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMs = durationMs,
        year = year,
        trackNumber = trackNumber,
        dateAddedSec = dateAddedSec,
        dateModifiedSec = dateModifiedSec,
        uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
        albumId = albumId,
        albumArtUri = albumArtUri(albumId)
    )

    private fun albumArtUri(albumId: Long): String =
        ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"),
            albumId
        ).toString()

    private fun sortTracks(input: List<Track>, sort: SortMode): List<Track> = when (sort) {
        SortMode.Alphabetical -> input.sortedBy { it.title.lowercase() }
        SortMode.Artist -> input.sortedWith(
            compareBy({ it.artist.lowercase() }, { it.album.lowercase() }, { it.trackNumber ?: 0 })
        )
        SortMode.DateAdded -> input.sortedByDescending { it.dateAddedSec }
        SortMode.DateModified -> input.sortedByDescending { it.dateModifiedSec }
        SortMode.Year -> input.sortedByDescending { it.year ?: 0 }
    }

    enum class ScanStateType { IDLE, SCANNING, ERROR }
    sealed class ScanState(val type: ScanStateType) {
        data object Idle : ScanState(ScanStateType.IDLE)
        data object Scanning : ScanState(ScanStateType.SCANNING)
        data class Error(val message: String) : ScanState(ScanStateType.ERROR)
    }
}
