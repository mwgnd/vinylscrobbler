package dev.lsy.vinylscrobbler.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {

    @Query("SELECT * FROM records ORDER BY artist COLLATE NOCASE, title COLLATE NOCASE")
    fun observeRecords(): Flow<List<RecordEntity>>

    @Query("SELECT * FROM tracks ORDER BY sortIndex")
    fun observeTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM records WHERE id = :id")
    suspend fun recordById(id: Long): RecordEntity?

    @Query("SELECT * FROM tracks WHERE recordId = :recordId ORDER BY sortIndex")
    suspend fun tracksFor(recordId: Long): List<TrackEntity>

    @Query("SELECT COUNT(*) FROM records")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<RecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<TrackEntity>)

    @Query("DELETE FROM records")
    suspend fun deleteRecords()

    @Query("DELETE FROM tracks")
    suspend fun deleteTracks()

    @Transaction
    suspend fun replaceAll(records: List<RecordEntity>, tracks: List<TrackEntity>) {
        deleteTracks()
        deleteRecords()
        insertRecords(records)
        insertTracks(tracks)
    }
}
