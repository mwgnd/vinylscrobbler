package dev.lsy.vinylscrobbler.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScrobbleDao {

    @Query("SELECT * FROM scrobbles ORDER BY timestamp DESC, id DESC")
    fun observeRecent(): Flow<List<ScrobbleEntity>>

    @Query("SELECT COUNT(*) FROM scrobbles")
    fun observeCount(): Flow<Int>

    @Insert
    suspend fun insertAll(items: List<ScrobbleEntity>)

    @Query("DELETE FROM scrobbles")
    suspend fun clear()
}
