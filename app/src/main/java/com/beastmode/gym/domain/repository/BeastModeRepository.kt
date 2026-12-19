package com.beastmode.gym.domain.repository

import com.beastmode.gym.domain.model.CompletedSessionWithSets
import com.beastmode.gym.domain.model.CoverOptionModel
import com.beastmode.gym.domain.model.EquipmentItemModel
import com.beastmode.gym.domain.model.EvolutionAnalytics
import com.beastmode.gym.domain.model.ExerciseCatalogItem
import com.beastmode.gym.domain.model.ExerciseHistorySessionTable
import com.beastmode.gym.domain.model.FinishedWorkoutDetail
import com.beastmode.gym.domain.model.GymModel
import com.beastmode.gym.domain.model.LoggedSetDetail
import com.beastmode.gym.domain.model.RoutineCardModel
import com.beastmode.gym.domain.model.RoutineExerciseSummary
import com.beastmode.gym.domain.model.UserSettings
import com.beastmode.gym.domain.model.WorkoutExercisePlan
import com.beastmode.gym.domain.model.WorkoutSessionPlan
import kotlinx.coroutines.flow.Flow

interface BeastModeRepository {
    suspend fun ensureSeeded()
    fun observeUserSettings(): Flow<UserSettings?>
    fun observeRoutines(): Flow<List<RoutineCardModel>>
    fun observeRoutineCovers(): Flow<List<CoverOptionModel>>
    fun observeExerciseCatalog(): Flow<List<ExerciseCatalogItem>>
    fun observeEquipmentCatalog(): Flow<List<EquipmentItemModel>>
    fun observeGyms(): Flow<List<GymModel>>
    fun observeCompletionsByEpochDay(): Flow<Map<Long, FinishedWorkoutDetail>>
    fun observeEvolutionAnalytics(): Flow<EvolutionAnalytics>
    fun observeDevSampleSessionCount(): Flow<Int>
    fun observeSavedRestModalities(): Flow<Map<Int, String>>
    fun observeActiveWeekCycle(): Flow<String>

    suspend fun saveRestDayModality(dayIndex: Int, modalityKey: String)
    suspend fun setActiveWeekCycle(cycle: String)
    suspend fun setActiveRoutine(routineId: String)
    suspend fun loadRoutineForEditor(routineId: String): RoutineCardModel?
    suspend fun saveRoutineEdits(
        routineId: String?,
        name: String,
        description: String,
        coverId: String,
        exercises: List<RoutineExerciseSummary>
    ): String
    suspend fun deleteCustomRoutine(routineId: String)

    suspend fun updateUserSettings(transform: (UserSettings) -> UserSettings)
    suspend fun selectActiveGym(gymId: String)
    suspend fun createOrSelectGym(name: String): String
    suspend fun renameGym(gymId: String, newName: String)
    suspend fun toggleGymEquipment(gymId: String, equipmentId: String)

    suspend fun loadWorkoutSessionPlan(routineId: String): WorkoutSessionPlan?
    suspend fun loadExerciseSwapPlan(
        currentPlan: WorkoutExercisePlan,
        newExerciseId: String,
        preferredUnit: String
    ): WorkoutExercisePlan?
    suspend fun loadExerciseHistoryTables(exerciseId: String): List<ExerciseHistorySessionTable>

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
    suspend fun loadCompletedSessionWithSets(sessionId: Long): CompletedSessionWithSets?
    suspend fun updateCompletedSessionSets(sessionId: Long, sets: List<LoggedSetDetail>)
    suspend fun deleteWorkoutSession(sessionId: Long)

    suspend fun exportBackupJson(): String
    suspend fun importBackupJson(json: String): Boolean

    suspend fun generateDevSampleData()
    suspend fun clearDevSampleData()
}
