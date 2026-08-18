package com.auragallery.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.auragallery.app.data.local.AuraGalleryDatabase
import com.auragallery.app.data.local.dao.AlbumDao
import com.auragallery.app.data.local.dao.EmbeddingDao
import com.auragallery.app.data.local.dao.IndexingStateDao
import com.auragallery.app.data.local.dao.PhotoDao
import com.auragallery.app.data.local.dao.RecentSearchDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AuraGalleryDatabase =
        Room.databaseBuilder(
            context,
            AuraGalleryDatabase::class.java,
            AuraGalleryDatabase.NAME
        )
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun providePhotoDao(db: AuraGalleryDatabase): PhotoDao = db.photoDao()
    @Provides fun provideEmbeddingDao(db: AuraGalleryDatabase): EmbeddingDao = db.embeddingDao()
    @Provides fun provideIndexingStateDao(db: AuraGalleryDatabase): IndexingStateDao = db.indexingStateDao()
    @Provides fun provideAlbumDao(db: AuraGalleryDatabase): AlbumDao = db.albumDao()
    @Provides fun provideRecentSearchDao(db: AuraGalleryDatabase): RecentSearchDao = db.recentSearchDao()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("auragallery_prefs") }
        )
}
