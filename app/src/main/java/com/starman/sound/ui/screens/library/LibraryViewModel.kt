package com.starman.sound.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.starman.sound.audio.StarmanPlayer
import com.starman.sound.library.MusicLibraryRepository
import com.starman.sound.library.models.Album
import com.starman.sound.library.models.Artist
import com.starman.sound.library.models.Genre
import com.starman.sound.library.models.LibraryTab
import com.starman.sound.library.models.SortMode
import com.starman.sound.library.models.Track
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repo: MusicLibraryRepository,
    private val player: StarmanPlayer
) : ViewModel() {

    val tab = MutableStateFlow(LibraryTab.Songs)
    val sort = MutableStateFlow(SortMode.Alphabetical)
    val query = MutableStateFlow("")

    val tracks: StateFlow<List<Track>> =
        repo.tracks.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val albums: StateFlow<List<Album>> =
        repo.albums.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val artists: StateFlow<List<Artist>> =
        repo.artists.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val genres: StateFlow<List<Genre>> =
        repo.genres.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val scanState = repo.scanState

    init {
        repo.startScanIfNeeded()
        repo.registerObserver()
    }

    fun setTab(t: LibraryTab) { tab.value = t }
    fun setSort(s: SortMode) { sort.value = s; repo.setSort(s) }
    fun setQuery(q: String) { query.value = q; repo.setSearch(q) }

    fun rescan() = repo.startScanIfNeeded(force = true)

    fun playFromList(list: List<Track>, index: Int) {
        player.playQueue(list, startIndex = index)
    }

    fun playArtist(name: String) {
        repo.setArtistFilter(null); repo.setGenreFilter(null); repo.setAlbumFilter(null)
        val list = tracks.value.filter { it.artist == name }
        if (list.isNotEmpty()) player.playQueue(list)
    }

    fun playAlbum(album: Album) {
        val list = tracks.value
            .filter { it.albumId == album.id }
            .sortedBy { it.trackNumber ?: 0 }
        if (list.isNotEmpty()) player.playQueue(list)
    }

    fun playGenre(name: String) {
        val list = tracks.value.filter { it.genre == name }
        if (list.isNotEmpty()) player.playQueue(list)
    }

    override fun onCleared() {
        super.onCleared()
        repo.unregisterObserver()
    }
}
