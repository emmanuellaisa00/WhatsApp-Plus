package com.arena.wacompanion.di

import android.content.Context
import androidx.room.Room
import com.arena.wacompanion.data.SecureDatabaseKeyProvider
import com.arena.wacompanion.data.local.AppDatabase
import com.arena.wacompanion.data.local.DownloadDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.sqlcipher.database.SupportFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun database(
        @ApplicationContext context: Context,
        databaseKeyProvider: SecureDatabaseKeyProvider
    ): AppDatabase {
        // v0.2 removes the old plaintext database rather than copying sensitive download metadata
        // through an unencrypted migration path. Local downloaded files are not removed.
        context.deleteDatabase("companion.db")
        return Room.databaseBuilder(context, AppDatabase::class.java, "companion_secure.db")
            .openHelperFactory(SupportFactory(databaseKeyProvider.passphrase()))
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides fun downloadDao(database: AppDatabase): DownloadDao = database.downloadDao()
}
