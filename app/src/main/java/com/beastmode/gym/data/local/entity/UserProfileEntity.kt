package com.beastmode.gym.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val bodyWeight: Double,
    val preferredUnit: String,
    val focus: String,
    val kgIncrement: Double,
    val lbsIncrement: Double,
    val autoStartRest: Boolean,
    val hapticFeedback: Boolean,
    val soundEffects: Boolean = true,
    val keepScreenOn: Boolean,
    val sleepBehavior: String = "WHILE_TRAINING",
    val showRir: Boolean,
    val defaultRestSeconds: Int,
    val quickExerciseUnitSwitch: Boolean,
    val weeklyPattern: String,
    val activeGymId: String
)
