package dev.lsy.vinylscrobbler.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RecordEntity::class, TrackEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class VinylDatabase : RoomDatabase() {
    abstract fun collectionDao(): CollectionDao
}
