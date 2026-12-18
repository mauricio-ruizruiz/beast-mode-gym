package com.beastmode.gym.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val drawable: String,
    val category: String,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val movementType: String,
    val trackingType: String,
    val defaultRestSeconds: Int,
    val requiredEquipment: List<String>,
    val defaultModifier: String,
    val compatibleModifiers: List<String>,
    val swapIds: List<String>
)
