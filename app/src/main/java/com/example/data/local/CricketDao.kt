package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CricketDao {
    @Query("SELECT * FROM live_state WHERE id = 1")
    fun observeLiveState(): Flow<LiveMatchEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiveState(entity: LiveMatchEntity)

    @Query("DELETE FROM live_state")
    suspend fun clearLiveState()

    @Query("SELECT * FROM saved_matches ORDER BY savedAt DESC")
    fun observeSavedMatches(): Flow<List<SavedMatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedMatch(entity: SavedMatchEntity)

    @Query("DELETE FROM saved_matches WHERE id = :id")
    suspend fun deleteSavedMatch(id: String)

    @Query("DELETE FROM saved_matches")
    suspend fun clearAllSavedMatches()
}
