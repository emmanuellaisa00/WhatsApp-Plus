package com.arena.wacompanion.di

import android.content.Context
import androidx.room.Room
import com.arena.wacompanion.data.local.AppDatabase
import com.arena.wacompanion.data.local.DownloadDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase = Room.databaseBuilder(
        context, AppDatabase::class.java, "companion.db"
    ).fallbackToDestructiveMigration().build()

    @Provides fun downloadDao(database: AppDatabase): DownloadDao = database.downloadDao()
}
