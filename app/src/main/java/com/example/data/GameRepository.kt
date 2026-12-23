package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class GameRepository(private val dao: GameDao) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val profileAdapter = moshi.adapter(PlayerProfileState::class.java)
    private val runAdapter = moshi.adapter(RunSnapshot::class.java)

    val profileFlow: Flow<PlayerProfileState?> = dao.observeProfile().map { entity ->
        entity?.let { runCatching { profileAdapter.fromJson(it.profileJson) }.getOrNull() }
    }

    val latestRunSummaryFlow: Flow<SavedRunEntity?> = dao.observeLatestRun()
    val allRunsFlow: Flow<List<SavedRunEntity>> = dao.observeAllRuns()

    fun decodeRunSnapshot(json: String): RunSnapshot? =
        runCatching { runAdapter.fromJson(json) }.getOrNull()

    suspend fun loadOrCreateProfile(): PlayerProfileState {
        val existing = dao.getProfile()
        if (existing != null) {
            runCatching { profileAdapter.fromJson(existing.profileJson) }.getOrNull()?.let { return it }
        }
        val fresh = PlayerProfileState(playerId = UUID.randomUUID().toString())
        saveProfile(fresh)
        return fresh
    }

    suspend fun saveProfile(profile: PlayerProfileState) {
        dao.saveProfile(
            PlayerProfileEntity(
                id = 1,
                playerId = profile.playerId,
                profileJson = profileAdapter.toJson(profile),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveRun(run: RunSnapshot) {
        if (run.sessionId.isBlank()) return
        dao.saveRun(
            SavedRunEntity(
                id = run.sessionId,
                roomName = run.roomName,
                nightNumber = run.nightNumber,
                isMultiplayer = run.isMultiplayer,
                runJson = runAdapter.toJson(run),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun loadLatestRun(): RunSnapshot? {
        val entity = dao.getLatestRun() ?: return null
        return runCatching { runAdapter.fromJson(entity.runJson) }.getOrNull()
    }

    suspend fun loadRunById(id: String): RunSnapshot? {
        val entity = dao.getRunById(id) ?: return null
        return runCatching { runAdapter.fromJson(entity.runJson) }.getOrNull()
    }

    suspend fun deleteRun(id: String) = dao.deleteRunById(id)

    suspend fun clearRuns() = dao.clearRuns()
}
