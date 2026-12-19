package com.beastmode.gym.data.local.seed

data class SeedRootDto(
    val schemaVersion: Int,
    val appName: String,
    val defaultUser: SeedUserDto,
    val covers: List<SeedCoverDto>,
    val completionCovers: List<SeedCoverDto>,
    val equipmentCatalog: List<SeedEquipmentDto>,
    val gyms: List<SeedGymDto>,
    val exercises: List<SeedExerciseDto>,
    val routines: List<SeedRoutineDto>
)

data class SeedUserDto(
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

data class SeedCoverDto(
    val id: String,
    val name: String,
    val drawable: String
)

data class SeedEquipmentDto(
    val id: String,
    val name: String,
    val category: String
)

data class SeedGymDto(
    val id: String,
    val name: String,
    val availableEquipment: List<String>
)

data class SeedExerciseDto(
    val id: String,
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

data class SeedRoutineDto(
    val id: String,
    val name: String,
    val description: String,
    val isActive: Boolean,
    val isTemplate: Boolean,
    val isBase: Boolean,
    val rotationOrder: Int,
    val weekCycle: String? = null,
    val blocks: List<SeedRoutineBlockDto>
)

data class SeedRoutineBlockDto(
    val id: String,
    val dayIndex: Int,
    val name: String,
    val blockType: String,
    val coverId: String,
    val exercises: List<SeedRoutineExerciseDto>
)

data class SeedRoutineExerciseDto(
    val exerciseId: String,
    val sets: Int,
    val repRange: String,
    val targetRir: Int,
    val restSeconds: Int,
    val modifier: String
)
