package com.starman.sound.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.starman.sound.library.MusicLibraryRepository
import com.starman.sound.library.models.Album
import com.starman.sound.library.models.Artist
import com.starman.sound.library.models.Genre
import com.starman.sound.library.models.LibraryTab
import com.starman.sound.library.models.SortMode
import com.starman.sound.library.models.Track
import com.starman.sound.ui.theme.GoldAccent
import com.starman.sound.ui.theme.NebulaSurface
import com.starman.sound.ui.theme.NebulaSurfaceVariant
import com.starman.sound.ui.theme.NebulaTeal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel = hiltViewModel(),
    onOpenPlayer: () -> Unit
) {
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Starman Sound",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            var sortOpen by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { sortOpen = true }) {
                    Icon(Icons.Filled.Sort, "Sort", tint = GoldAccent)
                }
                DropdownMenu(
                    expanded = sortOpen,
                    onDismissRequest = { sortOpen = false }
                ) {
                    SortMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(mode.displayName) },
                            onClick = { viewModel.setSort(mode); sortOpen = false }
                        )
                    }
                }
            }
            IconButton(onClick = { viewModel.rescan() }) {
                Icon(Icons.Filled.Refresh, "Rescan", tint = NebulaTeal)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = viewModel::setQuery,
            placeholder = { Text("Search songs, artists, albums") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = NebulaSurface,
                unfocusedContainerColor = NebulaSurface
            ),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            LibraryTab.entries.forEachIndexed { i, t ->
                SegmentedButton(
                    selected = tab == t,
                    onClick = { viewModel.setTab(t) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = i,
                        count = LibraryTab.entries.size
                    )
                ) { Text(t.displayName) }
            }
        }

        Text(
            "Sort: ${sort.displayName}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.padding(top = 8.dp)
        )

        if (scanState is MusicLibraryRepository.ScanState.Scanning) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = GoldAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("Scanning library...", color = Color.White)
            }
        }

        when (tab) {
            LibraryTab.Songs -> TracksList(tracks) { idx ->
                viewModel.playFromList(tracks, idx); onOpenPlayer()
            }
            LibraryTab.Albums -> AlbumsList(albums) { album ->
                viewModel.playAlbum(album); onOpenPlayer()
            }
            LibraryTab.Artists -> ArtistsList(artists) { artist ->
                viewModel.playArtist(artist.name); onOpenPlayer()
            }
            LibraryTab.Genres -> GenresList(genres) { genre ->
                viewModel.playGenre(genre.name); onOpenPlayer()
            }
        }
    }
}

@Composable
private fun TracksList(items: List<Track>, onPlay: (Int) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        if (items.isEmpty()) item { EmptyHint("No songs found yet") }
        items(items, key = { it.id }) { track ->
            val index = items.indexOf(track)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlay(index) }
                    .padding(vertical = 8.dp)
            ) {
                AlbumArtwork(track.albumArtUri, fallback = { Icon(Icons.Outlined.MusicNote, null) })
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${track.artist} - ${track.album}",
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(
                    formatDuration(track.durationMs),
                    color = Color.White.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
        }
    }
}

@Composable
private fun AlbumsList(items: List<Album>, onClick: (Album) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        if (items.isEmpty()) item { EmptyHint("No albums") }
        items(items, key = { it.id }) { album ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClick(album) }
                    .padding(vertical = 8.dp)
            ) {
                AlbumArtwork(album.artUri, fallback = { Icon(Icons.Outlined.Album, null) })
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(album.title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${album.artist} - ${album.trackCount} tracks",
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
        }
    }
}

@Composable
private fun ArtistsList(items: List<Artist>, onClick: (Artist) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        if (items.isEmpty()) item { EmptyHint("No artists") }
        items(items, key = { it.name }) { artist ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClick(artist) }
                    .padding(vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NebulaSurfaceVariant),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Person, null, tint = Color.White) }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(artist.name, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${artist.trackCount} tracks - ${artist.albumCount} albums",
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
        }
    }
}

@Composable
private fun GenresList(items: List<Genre>, onClick: (Genre) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        if (items.isEmpty()) item { EmptyHint("No genre tags found") }
        items(items, key = { it.name }) { genre ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClick(genre) }
                    .padding(vertical = 16.dp)
            ) {
                Text(genre.name, color = Color.White, style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f))
                Text("${genre.trackCount}", color = GoldAccent,
                    style = MaterialTheme.typography.titleMedium)
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
        }
    }
}

@Composable
private fun AlbumArtwork(uri: String?, fallback: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(NebulaSurfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (uri != null) {
            AsyncImage(model = uri, contentDescription = null,
                modifier = Modifier.fillMaxSize())
        } else fallback()
    }
}

@Composable
private fun EmptyHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 64.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White.copy(alpha = 0.6f),
            style = MaterialTheme.typography.bodyLarge)
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}
