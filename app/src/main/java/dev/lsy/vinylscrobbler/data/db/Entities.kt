package dev.lsy.vinylscrobbler.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "records")
data class RecordEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val coverUrl: String?,
    val catalogNumber: String?,
    val format: String?,
    val coverStyle: Int,
)

@Entity(tableName = "tracks", indices = [Index("recordId")])
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordId: Long,
    val sideName: String,
    val position: String,
    val title: String,
    val sortIndex: Int,
    val artist: String? = null,
    /** Cached by a version that dropped tracks and artists; replaced the next time it is opened. */
    @ColumnInfo(defaultValue = "0") val outdated: Boolean = false,
)

@Entity(tableName = "scrobbles")
data class ScrobbleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val artist: String,
    val track: String,
    val timestamp: Long,
)
