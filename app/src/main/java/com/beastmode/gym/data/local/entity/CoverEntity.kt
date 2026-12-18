package com.beastmode.gym.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "covers")
data class CoverEntity(
    @PrimaryKey val id: String,
    val name: String,
    val drawable: String,
    val isCompletionCover: Boolean
)
