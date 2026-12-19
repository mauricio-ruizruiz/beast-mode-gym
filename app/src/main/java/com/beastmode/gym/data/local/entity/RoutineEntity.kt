package com.beastmode.gym.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val isActive: Boolean,
    val isTemplate: Boolean,
    val isBase: Boolean,
    val rotationOrder: Int,
    val weekCycle: String? = null
)
