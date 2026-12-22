package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val playerId: String,
    val profileJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_run")
data class SavedRunEntity(
    @PrimaryKey val id: String,
    val roomName: String,
    val nightNumber: Int,
    val isMultiplayer: Boolean,
    val runJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)
