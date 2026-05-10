package com.starman.sound.library.models

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String?,
    val durationMs: Long,
    val year: Int?,
    val trackNumber: Int?,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val uri: android.net.Uri,
    val albumId: Long,
    val albumArtUri: String?
)

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val trackCount: Int,
    val artUri: String?
)

data class Artist(
    val name: String,
    val trackCount: Int,
    val albumCount: Int
)

data class Genre(
    val name: String,
    val trackCount: Int
)

enum class SortMode(val displayName: String) {
    Alphabetical("A - Z"),
    Artist("Artist"),
    DateAdded("Date Added"),
    DateModified("Date Modified"),
    Year("Year")
}

enum class LibraryTab(val displayName: String) {
    Songs("Songs"), Albums("Albums"), Artists("Artists"), Genres("Genres")
}
