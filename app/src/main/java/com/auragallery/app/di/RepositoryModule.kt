package com.auragallery.app.di

import com.auragallery.app.data.repository.IndexingRepositoryImpl
import com.auragallery.app.data.repository.PhotoRepositoryImpl
import com.auragallery.app.data.repository.PreferencesRepositoryImpl
import com.auragallery.app.domain.repository.IndexingRepository
import com.auragallery.app.domain.repository.PhotoRepository
import com.auragallery.app.domain.repository.PreferencesRepository
import com.auragallery.app.data.vector.LocalVectorIndex
import com.auragallery.app.domain.repository.SearchRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds @Singleton
    abstract fun bindPhotoRepository(impl: PhotoRepositoryImpl): PhotoRepository

    @Binds @Singleton
    abstract fun bindIndexingRepository(impl: IndexingRepositoryImpl): IndexingRepository

    @Binds @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds @Singleton
    abstract fun bindSearchRepository(impl: LocalVectorIndex): SearchRepository
}
