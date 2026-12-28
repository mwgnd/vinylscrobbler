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

/**
 * Tracklists cached so far lack the artist of each track and every multi-part piece. A cached list
 * does not show whether it is affected, so all of them are marked and replaced one by one when
 * opened. Demo records (the only ones with a generated cover) have nothing to fetch.
 */
internal val MIGRATION_4_5_SQL = listOf(
    "ALTER TABLE tracks ADD COLUMN artist TEXT",
    "ALTER TABLE tracks ADD COLUMN outdated INTEGER NOT NULL DEFAULT 0",
    "UPDATE tracks SET outdated = 1 WHERE recordId IN (SELECT id FROM records WHERE coverStyle = 0)",
)

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) = MIGRATION_4_5_SQL.forEach(db::execSQL)
}

@Database(
    entities = [RecordEntity::class, TrackEntity::class, ScrobbleEntity::class],
    version = 5,
    exportSchema = true,
)
abstract class VinylDatabase : RoomDatabase() {
    abstract fun collectionDao(): CollectionDao
    abstract fun scrobbleDao(): ScrobbleDao
}
