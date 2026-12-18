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
    val keepScreenOn: Boolean,
    val showRir: Boolean,
    val defaultRestSeconds: Int,
    val quickExerciseUnitSwitch: Boolean,
    val weeklyPattern: String,
    val activeGymId: String
)
