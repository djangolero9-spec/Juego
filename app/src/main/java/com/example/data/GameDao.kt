package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id IN (1, 2, 3) ORDER BY id ASC")
    fun observeAllProfiles(): Flow<List<PlayerProfileEntity>>

    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfile(): PlayerProfileEntity?

    @Query("SELECT * FROM player_profile WHERE id = :slot LIMIT 1")
    suspend fun getProfileBySlot(slot: Int): PlayerProfileEntity?

    @Query("SELECT * FROM player_profile WHERE id IN (1, 2, 3) ORDER BY id ASC")
    suspend fun getAllProfiles(): List<PlayerProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(entity: PlayerProfileEntity)

    @Query("DELETE FROM player_profile WHERE id = :slot")
    suspend fun deleteProfileBySlot(slot: Int)

    @Query("SELECT * FROM saved_run ORDER BY updatedAt DESC LIMIT 1")
    fun observeLatestRun(): Flow<SavedRunEntity?>

    @Query("SELECT * FROM saved_run ORDER BY updatedAt DESC")
    fun observeAllRuns(): Flow<List<SavedRunEntity>>

    @Query("SELECT * FROM saved_run ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestRun(): SavedRunEntity?

    @Query("SELECT * FROM saved_run WHERE id = :id LIMIT 1")
    suspend fun getRunById(id: String): SavedRunEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRun(entity: SavedRunEntity)

    @Query("DELETE FROM saved_run WHERE id = :id")
    suspend fun deleteRunById(id: String)

    @Query("DELETE FROM saved_run")
    suspend fun clearRuns()
}
