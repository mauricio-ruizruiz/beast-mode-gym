package com.beastmode.gym.data.repository

import com.beastmode.gym.data.local.BeastModeDatabase
import com.beastmode.gym.data.local.entity.CoverEntity
import com.beastmode.gym.data.local.entity.ExerciseEntity
import com.beastmode.gym.data.local.entity.GymEntity
import com.beastmode.gym.data.local.entity.RoutineBlockEntity
import com.beastmode.gym.data.local.entity.RoutineEntity
import com.beastmode.gym.data.local.entity.RoutineExerciseEntity
import com.beastmode.gym.data.local.entity.SetLogEntity
import com.beastmode.gym.data.local.entity.UserProfileEntity
import com.beastmode.gym.data.local.entity.WorkoutSessionEntity
import com.beastmode.gym.data.local.seed.DatabaseSeeder
import com.beastmode.gym.domain.model.EquipmentItemModel
import com.beastmode.gym.domain.model.FinishedWorkoutDetail
import com.beastmode.gym.domain.model.RoutineCardModel
import com.beastmode.gym.domain.model.SwapExerciseOption
import com.beastmode.gym.domain.model.UserSettings
import com.beastmode.gym.domain.model.WorkoutExercisePlan
import com.beastmode.gym.domain.model.WorkoutSessionPlan
import com.beastmode.gym.domain.model.WorkoutSetInput
import com.beastmode.gym.domain.repository.BeastModeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class BeastModeRepositoryImpl(
    private val database: BeastModeDatabase,
    private val seeder: DatabaseSeeder
) : BeastModeRepository {

    private val dao = database.beastModeDao()

    override suspend fun ensureSeeded() {
        seeder.ensureSeeded()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeUserSettings(): Flow<UserSettings?> {
        return dao.observeUserProfile().flatMapLatest { profile ->
            if (profile == null) {
                flowOf(null)
            } else {
                dao.observeGymById(profile.activeGymId).combine(flowOf(profile)) { gym, user ->
                    user.toUserSettings(gym)
                }
            }
        }
    }

    override fun observeRoutines(): Flow<List<RoutineCardModel>> {
        return combine(
            dao.observeRoutinesOrdered(),
            dao.observeAllBlocks(),
            dao.observeAllRoutineExercises(),
            dao.observeAllCovers()
        ) { routines, blocks, routineExercises, covers ->
            val blockByRoutine = blocks.groupBy { it.routineId }
            val exercisesByBlock = routineExercises.groupBy { it.blockId }
            val coverById = covers.associateBy { it.id }

            routines.map { routine ->
                val primaryBlock = blockByRoutine[routine.id]?.firstOrNull()
                val blockExercises = primaryBlock?.let { exercisesByBlock[it.id] }.orEmpty()
                val cover = primaryBlock?.let { coverById[it.coverId] }
                RoutineCardModel(
                    id = routine.id,
                    name = routine.name,
                    description = routine.description,
                    isActive = routine.isActive,
                    isBase = routine.isBase,
                    rotationOrder = routine.rotationOrder,
                    blockId = primaryBlock?.id.orEmpty(),
                    blockType = primaryBlock?.blockType ?: "CUSTOM",
                    coverDrawable = cover?.drawable ?: primaryBlock?.coverId.orEmpty(),
                    coverTitle = cover?.name ?: routine.name,
                    exerciseCount = blockExercises.size,
                    totalSets = blockExercises.sumOf { it.sets }
                )
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeEquipmentCatalog(): Flow<List<EquipmentItemModel>> {
        val activeGymEquipmentFlow = dao.observeUserProfile().flatMapLatest { profile ->
            if (profile == null) {
                flowOf(emptySet())
            } else {
                dao.observeGymById(profile.activeGymId).combine(flowOf(Unit)) { gym, _ ->
                    gym?.availableEquipment?.toSet().orEmpty()
                }
            }
        }

        return combine(dao.observeAllEquipment(), activeGymEquipmentFlow) { equipment, availableIds ->
            equipment.map { item ->
                EquipmentItemModel(
                    id = item.id,
                    name = item.name,
                    category = item.category,
                    drawable = item.drawable,
                    isAvailableInActiveGym = item.id in availableIds
                )
            }
        }
    }

    override suspend fun setActiveRoutine(routineId: String) {
        dao.setActiveRoutine(routineId)
    }

    override suspend fun loadWorkoutSessionPlan(routineId: String): WorkoutSessionPlan? {
        ensureSeeded()
        val profile = dao.getUserProfileOnce() ?: return null
        val routine = dao.getRoutineById(routineId) ?: return null
        val block = dao.getBlocksForRoutine(routineId).firstOrNull() ?: return null
        val blockExercises = dao.getRoutineExercisesForBlock(block.id)
        val allExercisesMap = dao.getAllExercises().associateBy { it.id }

        val plans = blockExercises.mapIndexedNotNull { index, rx ->
            val entity = allExercisesMap[rx.exerciseId] ?: return@mapIndexedNotNull null
            buildExercisePlan(
                planKey = "${rx.id}_$index",
                entity = entity,
                setsCount = rx.sets,
                repRange = rx.repRange,
                targetRir = rx.targetRir,
                restSeconds = rx.restSeconds,
                activeModifier = rx.modifier.ifBlank { entity.defaultModifier },
                preferredUnit = profile.preferredUnit,
                allExercisesMap = allExercisesMap
            )
        }

        return WorkoutSessionPlan(
            routineId = routine.id,
            routineName = routine.name,
            blockId = block.id,
            blockName = block.name,
            userSettings = profile.toUserSettings(null),
            exercises = plans
        )
    }

    override suspend fun loadExerciseSwapPlan(
        currentPlan: WorkoutExercisePlan,
        newExerciseId: String,
        preferredUnit: String
    ): WorkoutExercisePlan? {
        val allExercisesMap = dao.getAllExercises().associateBy { it.id }
        val newEntity = allExercisesMap[newExerciseId] ?: return null
        return buildExercisePlan(
            planKey = currentPlan.planKey,
            entity = newEntity,
            setsCount = currentPlan.sets.size,
            repRange = currentPlan.repRange,
            targetRir = currentPlan.targetRir,
            restSeconds = newEntity.defaultRestSeconds,
            activeModifier = newEntity.defaultModifier,
            preferredUnit = preferredUnit,
            allExercisesMap = allExercisesMap
        )
    }

    override suspend fun finishWorkout(
        routineId: String,
        blockId: String,
        routineName: String,
        startedAtMillis: Long,
        durationSeconds: Int,
        exercises: List<WorkoutExercisePlan>,
        userBodyWeightKg: Double
    ): Long {
        val existingSessions = dao.getSessionCount()
        val completionCovers = dao.getCompletionCovers()
        val chosenCover = if (completionCovers.isNotEmpty()) {
            completionCovers[existingSessions % completionCovers.size]
        } else {
            CoverEntity(
                id = "cover_finish_01",
                name = "Bestia Desatada",
                drawable = "cover_finish_01",
                isCompletionCover = true
            )
        }

        var totalVolumeKg = 0.0
        var completedSetsCount = 0
        val logsToInsert = mutableListOf<SetLogEntity>()

        exercises.forEach { ex ->
            ex.sets.forEach { set ->
                if (set.isCompleted) {
                    completedSetsCount += 1
                    val weightKg = if (set.unit.equals("LBS", ignoreCase = true)) {
                        set.weight * LBS_TO_KG
                    } else {
                        set.weight
                    }
                    totalVolumeKg += when (ex.trackingType) {
                        "WEIGHT_REPS" -> weightKg * set.reps
                        "BODYWEIGHT_OPTIONAL_LOAD" -> (userBodyWeightKg + weightKg) * set.reps
                        "DISTANCE_OR_TIME_LOAD" -> weightKg
                        else -> 0.0
                    }
                }
                logsToInsert.add(
                    SetLogEntity(
                        sessionId = 0L,
                        exerciseId = ex.exerciseId,
                        exerciseName = ex.exerciseName,
                        setNumber = set.setNumber,
                        modifier = ex.activeModifier,
                        trackingType = ex.trackingType,
                        weight = set.weight,
                        unit = set.unit,
                        reps = set.reps,
                        timeSeconds = set.timeSeconds,
                        targetRir = ex.targetRir,
                        isCompleted = set.isCompleted
                    )
                )
            }
        }

        val sessionId = dao.insertWorkoutSession(
            WorkoutSessionEntity(
                routineId = routineId,
                blockId = blockId,
                routineName = routineName,
                startedAtMillis = startedAtMillis,
                finishedAtMillis = System.currentTimeMillis(),
                durationSeconds = durationSeconds,
                totalVolumeKg = totalVolumeKg,
                completedSetsCount = completedSetsCount,
                completionCoverId = chosenCover.id
            )
        )

        if (logsToInsert.isNotEmpty()) {
            dao.insertSetLogs(logsToInsert.map { it.copy(sessionId = sessionId) })
        }

        advancePplulRotationIfBase(routineId)
        return sessionId
    }

    override suspend fun getFinishedWorkoutDetail(sessionId: Long): FinishedWorkoutDetail? {
        val session = dao.getWorkoutSessionById(sessionId) ?: return null
        val profile = dao.getUserProfileOnce()
        val cover = dao.getCoverById(session.completionCoverId)
        return FinishedWorkoutDetail(
            sessionId = session.id,
            routineName = session.routineName,
            durationSeconds = session.durationSeconds,
            totalVolumeKg = session.totalVolumeKg,
            preferredUnit = profile?.preferredUnit ?: "KG",
            completedSetsCount = session.completedSetsCount,
            completionCoverDrawable = cover?.drawable ?: session.completionCoverId,
            completionCoverTitle = cover?.name ?: "Bestia Desatada"
        )
    }

    private suspend fun buildExercisePlan(
        planKey: String,
        entity: ExerciseEntity,
        setsCount: Int,
        repRange: String,
        targetRir: Int,
        restSeconds: Int,
        activeModifier: String,
        preferredUnit: String,
        allExercisesMap: Map<String, ExerciseEntity>
    ): WorkoutExercisePlan {
        val previousLogs = dao.getLastCompletedSetLogsForExercise(entity.id)
        val defaultReps = parseDefaultReps(repRange)
        val defaultTime = parseDefaultTimeSeconds(repRange)
        val defaultWeight = defaultStartingWeight(entity)

        val sets = (1..setsCount.coerceAtLeast(1)).map { setNumber ->
            val prev = previousLogs.getOrNull(setNumber - 1) ?: previousLogs.lastOrNull()
            WorkoutSetInput(
                setNumber = setNumber,
                weight = prev?.weight ?: defaultWeight,
                unit = prev?.unit ?: preferredUnit,
                reps = prev?.reps ?: defaultReps,
                timeSeconds = prev?.timeSeconds ?: defaultTime,
                isCompleted = false
            )
        }

        val swapOptions = entity.swapIds.mapNotNull { swapId ->
            allExercisesMap[swapId]?.let { swap ->
                SwapExerciseOption(
                    id = swap.id,
                    name = swap.name,
                    drawable = swap.drawable,
                    trackingType = swap.trackingType,
                    defaultModifier = swap.defaultModifier,
                    compatibleModifiers = swap.compatibleModifiers,
                    primaryMuscles = swap.primaryMuscles,
                    defaultRestSeconds = swap.defaultRestSeconds,
                    swapIds = swap.swapIds,
                    requiredEquipment = swap.requiredEquipment
                )
            }
        }

        return WorkoutExercisePlan(
            planKey = planKey,
            exerciseId = entity.id,
            exerciseName = entity.name,
            drawable = entity.drawable,
            trackingType = entity.trackingType,
            primaryMuscles = entity.primaryMuscles,
            repRange = repRange,
            targetRir = targetRir,
            restSeconds = restSeconds,
            activeModifier = activeModifier,
            compatibleModifiers = entity.compatibleModifiers,
            activeUnit = previousLogs.firstOrNull()?.unit ?: preferredUnit,
            usesBarbell = "eq_olympic_barbell" in entity.requiredEquipment,
            swapOptions = swapOptions,
            sets = sets
        )
    }

    private suspend fun advancePplulRotationIfBase(completedRoutineId: String) {
        val completed = dao.getRoutineById(completedRoutineId) ?: return
        if (!completed.isBase) return
        val baseRoutines = dao.getBaseRoutinesOrdered()
        if (baseRoutines.isEmpty()) return
        val currentIndex = baseRoutines.indexOfFirst { it.id == completedRoutineId }
        val nextIndex = if (currentIndex >= 0) (currentIndex + 1) % baseRoutines.size else 0
        dao.setActiveRoutine(baseRoutines[nextIndex].id)
    }

    private fun parseDefaultReps(repRange: String): Int {
        if (repRange.endsWith("s", ignoreCase = true)) return 0
        val firstPart = repRange.split("-", " ").firstOrNull()?.filter { it.isDigit() }
        return firstPart?.toIntOrNull()?.coerceAtLeast(1) ?: 10
    }

    private fun parseDefaultTimeSeconds(repRange: String): Int {
        if (!repRange.endsWith("s", ignoreCase = true)) return 45
        val digits = repRange.filter { it.isDigit() }
        return digits.toIntOrNull()?.coerceAtLeast(10) ?: 45
    }

    private fun defaultStartingWeight(entity: ExerciseEntity): Double {
        return when {
            entity.trackingType == "BODYWEIGHT_OPTIONAL_LOAD" -> 0.0
            entity.trackingType == "TIME_SECONDS" -> 0.0
            "eq_olympic_barbell" in entity.requiredEquipment -> 40.0
            "eq_kettlebells" in entity.requiredEquipment -> 16.0
            "eq_dumbbells" in entity.requiredEquipment -> 12.0
            else -> 20.0
        }
    }

    private fun UserProfileEntity.toUserSettings(gym: GymEntity?): UserSettings {
        return UserSettings(
            name = name,
            bodyWeight = bodyWeight,
            preferredUnit = preferredUnit,
            focus = focus,
            kgIncrement = kgIncrement,
            lbsIncrement = lbsIncrement,
            autoStartRest = autoStartRest,
            hapticFeedback = hapticFeedback,
            keepScreenOn = keepScreenOn,
            showRir = showRir,
            defaultRestSeconds = defaultRestSeconds,
            quickExerciseUnitSwitch = quickExerciseUnitSwitch,
            weeklyPattern = weeklyPattern,
            activeGymId = activeGymId,
            activeGymName = gym?.name ?: "Mi Gimnasio"
        )
    }

    companion object {
        private const val LBS_TO_KG = 0.45359237
    }
}
