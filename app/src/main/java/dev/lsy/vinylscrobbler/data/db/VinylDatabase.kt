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

/**
 * Side names used to be stored with the German label baked in ("SEITE A"), which left English
 * users looking at "SEITE" in the tracklist. Only the bare letter is stored now; strip the old
 * prefix from cached rows so they render in the selected language too.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE tracks SET sideName = TRIM(SUBSTR(sideName, 7)) WHERE sideName LIKE 'SEITE %'")
    }
}

/**
 * Numbered tracklists ("1" … "12") used to be split into sides by their first character, which
 * filed "10" under side "1" and scrambled the play order. Those rows cannot be regrouped in place —
 * their sortIndex already carries the wrong order — so drop every track whose side is not a letter;
 * CollectionRepository.getRecord re-fetches a release whose tracklist is empty.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DELETE FROM tracks WHERE recordId IN (SELECT recordId FROM tracks WHERE sideName NOT GLOB '[A-Z]')")
    }
}

@Database(
    entities = [RecordEntity::class, TrackEntity::class, ScrobbleEntity::class],
    version = 4,
    exportSchema = true,
)
abstract class VinylDatabase : RoomDatabase() {
    abstract fun collectionDao(): CollectionDao
    abstract fun scrobbleDao(): ScrobbleDao
}
