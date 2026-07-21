package dev.lsy.vinylscrobbler.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS scrobbles (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "artist TEXT NOT NULL, " +
                "track TEXT NOT NULL, " +
                "timestamp INTEGER NOT NULL)"
        )
    }
}

@Database(
    entities = [RecordEntity::class, TrackEntity::class, ScrobbleEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class VinylDatabase : RoomDatabase() {
    abstract fun collectionDao(): CollectionDao
    abstract fun scrobbleDao(): ScrobbleDao
}
