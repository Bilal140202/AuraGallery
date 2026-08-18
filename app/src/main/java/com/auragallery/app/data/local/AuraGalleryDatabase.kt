package com.auragallery.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.auragallery.app.data.local.dao.AlbumDao
import com.auragallery.app.data.local.dao.EmbeddingDao
import com.auragallery.app.data.local.dao.IndexingStateDao
import com.auragallery.app.data.local.dao.PhotoDao
import com.auragallery.app.data.local.dao.RecentSearchDao
import com.auragallery.app.data.local.entity.AlbumEntity
import com.auragallery.app.data.local.entity.EmbeddingEntity
import com.auragallery.app.data.local.entity.IndexingStateEntity
import com.auragallery.app.data.local.entity.PhotoEntity
import com.auragallery.app.data.local.entity.RecentSearchEntity

@Database(
    entities = [
        PhotoEntity::class,
        EmbeddingEntity::class,
        IndexingStateEntity::class,
        AlbumEntity::class,
        RecentSearchEntity::class,
    ],
    version = AuraGalleryDatabase.VERSION,
    exportSchema = true,
)
abstract class AuraGalleryDatabase : RoomDatabase() {

    abstract fun photoDao(): PhotoDao
    abstract fun embeddingDao(): EmbeddingDao
    abstract fun indexingStateDao(): IndexingStateDao
    abstract fun albumDao(): AlbumDao
    abstract fun recentSearchDao(): RecentSearchDao

    companion object {
        const val VERSION = 1
        const val NAME = "auragallery.db"
    }
}
