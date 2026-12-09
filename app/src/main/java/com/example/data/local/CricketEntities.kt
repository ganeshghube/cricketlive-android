package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "live_state")
data class LiveMatchEntity(
    @PrimaryKey val id: Int = 1,
    val matchJson: String = "",
    val undoStackJson: String = "",
    val squadJson: String = "",
    val currentHistoryId: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_matches")
data class SavedMatchEntity(
    @PrimaryKey val id: String,
    val title: String,
    val location: String,
    val ground: String,
    val venue: String,
    val savedAt: Long,
    val dateLabel: String,
    val batTeam: String,
    val bowlTeam: String,
    val score: String,
    val overs: String,
    val maxOvers: Int,
    val innings: Int,
    val target: Int,
    val fullStateJson: String
)
