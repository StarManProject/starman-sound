package com.starman.sound.library.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [TrackEntity::class], version = 1, exportSchema = false)
abstract class StarmanDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
}
