package com.starman.sound.di

import android.content.Context
import androidx.room.Room
import com.starman.sound.library.db.StarmanDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): StarmanDatabase =
        Room.databaseBuilder(context, StarmanDatabase::class.java, "starman.db")
            .fallbackToDestructiveMigration()
            .build()
}
