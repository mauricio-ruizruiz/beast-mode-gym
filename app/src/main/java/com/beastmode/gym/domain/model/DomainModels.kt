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
    val keepScreenOn: Boolean,
    val showRir: Boolean,
    val defaultRestSeconds: Int,
    val quickExerciseUnitSwitch: Boolean,
    val weeklyPattern: String,
    val activeGymId: String,
    val activeGymName: String
)

data class RoutineCardModel(
    val id: String,
    val name: String,
    val description: String,
    val isActive: Boolean,
    val isBase: Boolean,
    val rotationOrder: Int,
    val blockId: String,
    val blockType: String,
    val coverDrawable: String,
    val coverTitle: String,
    val exerciseCount: Int,
    val totalSets: Int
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
    val usesBarbell: Boolean,
    val swapOptions: List<SwapExerciseOption>,
    val sets: List<WorkoutSetInput>
)

data class WorkoutSessionPlan(
    val routineId: String,
    val routineName: String,
    val blockId: String,
    val blockName: String,
    val userSettings: UserSettings,
    val exercises: List<WorkoutExercisePlan>
)

data class FinishedWorkoutDetail(
    val sessionId: Long,
    val routineName: String,
    val durationSeconds: Int,
    val totalVolumeKg: Double,
    val preferredUnit: String,
    val completedSetsCount: Int,
    val completionCoverDrawable: String,
    val completionCoverTitle: String
)
