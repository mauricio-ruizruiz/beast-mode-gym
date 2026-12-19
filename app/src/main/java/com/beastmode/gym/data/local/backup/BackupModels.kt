package com.beastmode.gym.data.local.backup

import com.beastmode.gym.data.local.entity.GymEntity
import com.beastmode.gym.data.local.entity.RoutineBlockEntity
import com.beastmode.gym.data.local.entity.RoutineEntity
import com.beastmode.gym.data.local.entity.RoutineExerciseEntity
import com.beastmode.gym.data.local.entity.SetLogEntity
import com.beastmode.gym.data.local.entity.UserProfileEntity
import com.beastmode.gym.data.local.entity.WorkoutSessionEntity

data class BeastModeBackupDto(
    val backupVersion: Int = 2,
    val exportedAtMillis: Long,
    val userProfile: UserProfileEntity?,
    val gyms: List<GymEntity>,
    val routines: List<RoutineEntity>,
    val routineBlocks: List<RoutineBlockEntity>,
    val routineExercises: List<RoutineExerciseEntity>,
    val workoutSessions: List<WorkoutSessionEntity>,
    val setLogs: List<SetLogEntity>
)
