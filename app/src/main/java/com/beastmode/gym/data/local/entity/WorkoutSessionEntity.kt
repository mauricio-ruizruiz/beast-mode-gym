package com.beastmode.gym.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: String,
    val blockId: String,
    val routineName: String,
    val startedAtMillis: Long,
    val finishedAtMillis: Long,
    val durationSeconds: Int,
    val totalVolumeKg: Double,
    val completedSetsCount: Int,
    val completionCoverId: String,
    val prCount: Int = 0,
    val achievements: List<String> = emptyList(),
    val isDevSample: Boolean = false
)
