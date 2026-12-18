package com.beastmode.gym.domain.repository

import com.beastmode.gym.domain.model.EquipmentItemModel
import com.beastmode.gym.domain.model.FinishedWorkoutDetail
import com.beastmode.gym.domain.model.RoutineCardModel
import com.beastmode.gym.domain.model.UserSettings
import com.beastmode.gym.domain.model.WorkoutExercisePlan
import com.beastmode.gym.domain.model.WorkoutSessionPlan
import kotlinx.coroutines.flow.Flow

interface BeastModeRepository {
    suspend fun ensureSeeded()
    fun observeUserSettings(): Flow<UserSettings?>
    fun observeRoutines(): Flow<List<RoutineCardModel>>
    fun observeEquipmentCatalog(): Flow<List<EquipmentItemModel>>
    suspend fun setActiveRoutine(routineId: String)
    suspend fun loadWorkoutSessionPlan(routineId: String): WorkoutSessionPlan?
    suspend fun loadExerciseSwapPlan(
        currentPlan: WorkoutExercisePlan,
        newExerciseId: String,
        preferredUnit: String
    ): WorkoutExercisePlan?

    suspend fun finishWorkout(
        routineId: String,
        blockId: String,
        routineName: String,
        startedAtMillis: Long,
        durationSeconds: Int,
        exercises: List<WorkoutExercisePlan>,
        userBodyWeightKg: Double
    ): Long

    suspend fun getFinishedWorkoutDetail(sessionId: Long): FinishedWorkoutDetail?
}
