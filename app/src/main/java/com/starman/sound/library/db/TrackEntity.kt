package com.starman.sound.library.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tracks",
    indices = [
        Index("artist"), Index("album"), Index("genre"),
        Index("dateAddedSec"), Index("title")
    ]
)
data class TrackEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String?,
    val durationMs: Long,
    val year: Int?,
    @ColumnInfo(name = "trackNumber") val trackNumber: Int?,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val albumId: Long
)
