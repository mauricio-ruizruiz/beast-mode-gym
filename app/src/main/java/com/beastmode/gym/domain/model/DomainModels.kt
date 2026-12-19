package com.beastmode.gym.domain.model

data class UserSettings(
    val name: String,
    val bodyWeight: Double,
    val preferredUnit: String,
    val focus: String,
    val kgIncrement: Double,
    val lbsIncrement: Double,
    val autoStartRest: Boolean,
    val hapticFeedback: Boolean,
    val hapticIntensity: String = "STRONG",
    val soundEffects: Boolean,
    val soundTone: String = "PULSE",
    val keepScreenOn: Boolean,
    val sleepBehavior: String,
    val standbyTimeoutSeconds: Int = 30,
    val showRir: Boolean,
    val defaultRestSeconds: Int,
    val quickExerciseUnitSwitch: Boolean,
    val weeklyPattern: String,
    val activeGymId: String,
    val activeGymName: String
)

data class RoutineExerciseSummary(
    val exerciseId: String,
    val name: String,
    val drawable: String,
    val sets: Int,
    val repRange: String,
    val targetRir: Int,
    val restSeconds: Int,
    val modifier: String
)

data class RoutineCardModel(
    val id: String,
    val name: String,
    val description: String,
    val isActive: Boolean,
    val isBase: Boolean,
    val rotationOrder: Int,
    val weekCycle: String? = null,
    val blockId: String,
    val blockType: String,
    val coverId: String,
    val coverDrawable: String,
    val coverTitle: String,
    val exerciseCount: Int,
    val totalSets: Int,
    val exercisesPreview: List<RoutineExerciseSummary> = emptyList()
)

data class CoverOptionModel(
    val id: String,
    val name: String,
    val drawable: String
)

data class ExerciseCatalogItem(
    val id: String,
    val name: String,
    val drawable: String,
    val category: String,
    val primaryMuscles: List<String>,
    val defaultRestSeconds: Int,
    val defaultModifier: String,
    val trackingType: String
)

data class GymModel(
    val id: String,
    val name: String,
    val availableEquipment: Set<String>
)

data class EquipmentItemModel(
    val id: String,
    val name: String,
    val category: String,
    val drawable: String,
    val isAvailableInActiveGym: Boolean
)

data class WorkoutSetInput(
    val setNumber: Int,
    val weight: Double,
    val unit: String,
    val reps: Int,
    val timeSeconds: Int,
    val rir: Int = 1,
    val isCompleted: Boolean
)

data class SwapExerciseOption(
    val id: String,
    val name: String,
    val drawable: String,
    val trackingType: String,
    val defaultModifier: String,
    val compatibleModifiers: List<String>,
    val primaryMuscles: List<String>,
    val defaultRestSeconds: Int,
    val swapIds: List<String>,
    val requiredEquipment: List<String>
)

enum class ExerciseCompletionState {
    PENDING,
    IN_PROGRESS,
    COMPLETED
}

data class WorkoutExercisePlan(
    val planKey: String,
    val exerciseId: String,
    val exerciseName: String,
    val drawable: String,
    val trackingType: String,
    val primaryMuscles: List<String>,
    val repRange: String,
    val targetRir: Int,
    val restSeconds: Int,
    val activeModifier: String,
    val compatibleModifiers: List<String>,
    val activeUnit: String,
    val usesPlates: Boolean,
    val swapOptions: List<SwapExerciseOption>,
    val sets: List<WorkoutSetInput>
) {
    val completedSetsCount: Int
        get() = sets.count { it.isCompleted }

    val completionState: ExerciseCompletionState
        get() = when {
            sets.isNotEmpty() && completedSetsCount == sets.size -> ExerciseCompletionState.COMPLETED
            completedSetsCount > 0 -> ExerciseCompletionState.IN_PROGRESS
            else -> ExerciseCompletionState.PENDING
        }
}

data class WorkoutSessionPlan(
    val routineId: String,
    val routineName: String,
    val blockId: String,
    val blockName: String,
    val coverDrawable: String,
    val userSettings: UserSettings,
    val exercises: List<WorkoutExercisePlan>
)

data class LoggedSetDetail(
    val id: Long,
    val exerciseId: String,
    val exerciseName: String,
    val setNumber: Int,
    val modifier: String,
    val trackingType: String,
    val weight: Double,
    val unit: String,
    val reps: Int,
    val timeSeconds: Int,
    val rir: Int,
    val targetRir: Int,
    val isCompleted: Boolean
)

data class FinishedWorkoutDetail(
    val sessionId: Long,
    val routineId: String,
    val routineName: String,
    val finishedAtMillis: Long,
    val durationSeconds: Int,
    val totalVolumeKg: Double,
    val preferredUnit: String,
    val completedSetsCount: Int,
    val completionCoverDrawable: String,
    val completionCoverTitle: String,
    val prCount: Int,
    val achievements: List<String>
)

data class CompletedSessionWithSets(
    val summary: FinishedWorkoutDetail,
    val sets: List<LoggedSetDetail>
)

data class ExerciseHistoryRow(
    val setNumber: Int,
    val weight: Double,
    val unit: String,
    val reps: Int,
    val timeSeconds: Int,
    val rir: Int,
    val trackingType: String,
    val modifier: String
)

data class ExerciseHistorySessionTable(
    val sessionId: Long,
    val routineName: String,
    val finishedAtMillis: Long,
    val rows: List<ExerciseHistoryRow>
)

data class VolumePoint(
    val label: String,
    val volumeKg: Double,
    val timestampMillis: Long
)

data class WeightProgressionPoint(
    val label: String,
    val weightKg: Double,
    val reps: Int,
    val timestampMillis: Long
)

data class ExerciseProgressionModel(
    val exerciseId: String,
    val exerciseName: String,
    val drawable: String,
    val category: String,
    val primaryMuscles: List<String>,
    val trackingType: String,
    val currentMaxKg: Double,
    val points: List<WeightProgressionPoint>
)

data class EvolutionAnalytics(
    val preferredUnit: String = "KG",
    val totalSessions30d: Int = 0,
    val totalVolume30dKg: Double = 0.0,
    val activeStreakWeeks: Int = 0,
    val totalPrs30d: Int = 0,
    val sessionVolumePoints: List<VolumePoint> = emptyList(),
    val weeklyVolumePoints: List<VolumePoint> = emptyList(),
    val rirDistribution: List<Pair<Int, Int>> = (0..5).map { it to 0 },
    val weeklyFrequencyCounts: List<Pair<String, Int>> = emptyList(),
    val exerciseProgressions: List<ExerciseProgressionModel> = emptyList(),
    val history: List<FinishedWorkoutDetail> = emptyList()
)
