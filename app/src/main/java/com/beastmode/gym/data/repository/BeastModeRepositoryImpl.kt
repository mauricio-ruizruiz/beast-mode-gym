package com.beastmode.gym.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.beastmode.gym.data.local.BeastModeDatabase
import com.beastmode.gym.data.local.backup.BeastModeBackupDto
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
import com.beastmode.gym.data.local.seed.DevDataSeeder
import com.beastmode.gym.domain.model.CompletedSessionWithSets
import com.beastmode.gym.domain.model.CoverOptionModel
import com.beastmode.gym.domain.model.EquipmentItemModel
import com.beastmode.gym.domain.model.EvolutionAnalytics
import com.beastmode.gym.domain.model.ExerciseCatalogItem
import com.beastmode.gym.domain.model.ExerciseHistoryRow
import com.beastmode.gym.domain.model.ExerciseHistorySessionTable
import com.beastmode.gym.domain.model.ExerciseProgressionModel
import com.beastmode.gym.domain.model.FinishedWorkoutDetail
import com.beastmode.gym.domain.model.GymModel
import com.beastmode.gym.domain.model.LoggedSetDetail
import com.beastmode.gym.domain.model.RoutineCardModel
import com.beastmode.gym.domain.model.RoutineExerciseSummary
import com.beastmode.gym.domain.model.SwapExerciseOption
import com.beastmode.gym.domain.model.UserSettings
import com.beastmode.gym.domain.model.VolumePoint
import com.beastmode.gym.domain.model.WeightProgressionPoint
import com.beastmode.gym.domain.model.WorkoutExercisePlan
import com.beastmode.gym.domain.model.WorkoutSessionPlan
import com.beastmode.gym.domain.model.WorkoutSetInput
import com.beastmode.gym.domain.repository.BeastModeRepository
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID

class BeastModeRepositoryImpl(
    context: Context,
    private val database: BeastModeDatabase,
    private val seeder: DatabaseSeeder,
    private val devSeeder: DevDataSeeder
) : BeastModeRepository {

    private val dao = database.beastModeDao()
    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val uiPrefs = context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)

    private val _restModalitiesFlow = MutableStateFlow(loadPersistedRestModalities())
    private val _activeWeekCycleFlow = MutableStateFlow(uiPrefs.getString(KEY_WEEK_CYCLE, "A") ?: "A")
    private val _extraPrefsVersionFlow = MutableStateFlow(0)

    private fun loadPersistedRestModalities(): Map<Int, String> {
        return (0..6).mapNotNull { day ->
            val saved = uiPrefs.getString("rest_day_$day", null)
            if (saved != null) day to saved else null
        }.toMap()
    }

    override fun observeSavedRestModalities(): Flow<Map<Int, String>> = _restModalitiesFlow.asStateFlow()

    override fun observeActiveWeekCycle(): Flow<String> = _activeWeekCycleFlow.asStateFlow()

    override suspend fun saveRestDayModality(dayIndex: Int, modalityKey: String) {
        uiPrefs.edit().putString("rest_day_$dayIndex", modalityKey).apply()
        _restModalitiesFlow.value = loadPersistedRestModalities()
    }

    override suspend fun setActiveWeekCycle(cycle: String) {
        val normalized = if (cycle == "B") "B" else "A"
        uiPrefs.edit().putString(KEY_WEEK_CYCLE, normalized).apply()
        _activeWeekCycleFlow.value = normalized
    }

    override suspend fun ensureSeeded() {
        seeder.ensureSeeded()
        devSeeder.ensureSeededOnDebugStartup()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeUserSettings(): Flow<UserSettings?> {
        return combine(dao.observeUserProfile(), _extraPrefsVersionFlow) { profile, _ -> profile }
            .flatMapLatest { profile ->
                if (profile == null) {
                    flowOf(null)
                } else {
                    dao.observeGymById(profile.activeGymId).map { gym ->
                        profile.toUserSettings(gym)
                    }
                }
            }
    }

    override fun observeRoutines(): Flow<List<RoutineCardModel>> {
        return combine(
            dao.observeRoutinesOrdered(),
            dao.observeAllBlocks(),
            dao.observeAllRoutineExercises(),
            dao.observeAllCovers(),
            dao.observeAllExercises()
        ) { routines, blocks, routineExercises, covers, allExercises ->
            val blockByRoutine = blocks.groupBy { it.routineId }
            val exercisesByBlock = routineExercises.groupBy { it.blockId }
            val coverById = covers.associateBy { it.id }
            val exerciseById = allExercises.associateBy { it.id }

            routines.map { routine ->
                val primaryBlock = blockByRoutine[routine.id]?.firstOrNull()
                val blockExercises = primaryBlock?.let { exercisesByBlock[it.id] }
                    .orEmpty()
                    .sortedBy { it.orderIndex }
                val cover = primaryBlock?.let { coverById[it.coverId] }
                val previews = blockExercises.mapNotNull { rx ->
                    val ex = exerciseById[rx.exerciseId] ?: return@mapNotNull null
                    RoutineExerciseSummary(
                        exerciseId = ex.id,
                        name = ex.name,
                        drawable = ex.drawable,
                        sets = rx.sets,
                        repRange = rx.repRange,
                        targetRir = rx.targetRir,
                        restSeconds = rx.restSeconds,
                        modifier = rx.modifier
                    )
                }

                RoutineCardModel(
                    id = routine.id,
                    name = routine.name,
                    description = routine.description,
                    isActive = routine.isActive,
                    isBase = routine.isBase,
                    rotationOrder = routine.rotationOrder,
                    weekCycle = routine.weekCycle,
                    blockId = primaryBlock?.id.orEmpty(),
                    blockType = primaryBlock?.blockType ?: "CUSTOM",
                    coverId = primaryBlock?.coverId ?: "cover_fullbody",
                    coverDrawable = cover?.drawable ?: primaryBlock?.coverId ?: "cover_fullbody",
                    coverTitle = cover?.name ?: routine.name,
                    exerciseCount = previews.size,
                    totalSets = previews.sumOf { it.sets },
                    exercisesPreview = previews
                )
            }
        }
    }

    override fun observeRoutineCovers(): Flow<List<CoverOptionModel>> {
        return dao.observeRoutineCovers().map { list ->
            list.map { CoverOptionModel(id = it.id, name = it.name, drawable = it.drawable) }
        }
    }

    override fun observeExerciseCatalog(): Flow<List<ExerciseCatalogItem>> {
        return dao.observeAllExercises().map { list ->
            list.map { ex ->
                ExerciseCatalogItem(
                    id = ex.id,
                    name = ex.name,
                    drawable = ex.drawable,
                    category = ex.category,
                    primaryMuscles = ex.primaryMuscles,
                    defaultRestSeconds = ex.defaultRestSeconds,
                    defaultModifier = ex.defaultModifier,
                    trackingType = ex.trackingType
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
                dao.observeGymById(profile.activeGymId).map { gym ->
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

    override fun observeGyms(): Flow<List<GymModel>> {
        return dao.observeAllGyms().map { list ->
            list.map { GymModel(it.id, it.name, it.availableEquipment.toSet()) }
        }
    }

    override fun observeCompletionsByEpochDay(): Flow<Map<Long, FinishedWorkoutDetail>> {
        return combine(
            dao.observeAllSessionsDesc(),
            dao.observeAllCovers(),
            dao.observeUserProfile()
        ) { sessions, covers, profile ->
            val zone = ZoneId.systemDefault()
            val coverMap = covers.associateBy { it.id }
            val unit = profile?.preferredUnit ?: "KG"

            val map = linkedMapOf<Long, FinishedWorkoutDetail>()
            sessions.forEach { s ->
                val epochDay = Instant.ofEpochMilli(s.finishedAtMillis)
                    .atZone(zone)
                    .toLocalDate()
                    .toEpochDay()
                if (!map.containsKey(epochDay)) {
                    map[epochDay] = s.toFinishedDetail(coverMap, unit)
                }
            }
            map
        }
    }

    override fun observeEvolutionAnalytics(): Flow<EvolutionAnalytics> {
        return combine(
            dao.observeAllSessionsDesc(),
            dao.observeAllCompletedSetLogs(),
            dao.observeAllCovers(),
            dao.observeUserProfile(),
            dao.observeAllExercises()
        ) { sessionsDesc, completedLogs, covers, profile, exercises ->
            val unit = profile?.preferredUnit ?: "KG"
            val coverMap = covers.associateBy { it.id }
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val thirtyDaysAgoMillis = today.minusDays(30).atStartOfDay(zone).toInstant().toEpochMilli()

            val sessionsAsc = sessionsDesc.sortedBy { it.finishedAtMillis }
            val sessions30d = sessionsAsc.filter { it.finishedAtMillis >= thirtyDaysAgoMillis }
            val shortFmt = DateTimeFormatter.ofPattern("dd/MM")

            val sessionVolumePoints = sessions30d.takeLast(14).map { s ->
                val date = Instant.ofEpochMilli(s.finishedAtMillis).atZone(zone).toLocalDate()
                VolumePoint(
                    label = date.format(shortFmt),
                    volumeKg = s.totalVolumeKg,
                    timestampMillis = s.finishedAtMillis
                )
            }

            val weeklyVolumePoints = (4 downTo 0).map { weeksBack ->
                val weekEnd = today.minusDays((weeksBack * 7).toLong())
                val weekStart = weekEnd.minusDays(6)
                val vol = sessionsAsc.filter { s ->
                    val d = Instant.ofEpochMilli(s.finishedAtMillis).atZone(zone).toLocalDate()
                    !d.isBefore(weekStart) && !d.isAfter(weekEnd)
                }.sumOf { it.totalVolumeKg }
                val label = if (weeksBack == 0) "Actual" else "Sem -$weeksBack"
                VolumePoint(
                    label = label,
                    volumeKg = vol,
                    timestampMillis = weekEnd.atStartOfDay(zone).toInstant().toEpochMilli()
                )
            }

            val esMonthFmt = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es"))
            val weeklyFrequencyCounts = (4 downTo 0).map { weeksBack ->
                val weekEnd = today.minusDays((weeksBack * 7).toLong())
                val weekStart = weekEnd.minusDays(6)
                val count = sessionsAsc.count { s ->
                    val d = Instant.ofEpochMilli(s.finishedAtMillis).atZone(zone).toLocalDate()
                    !d.isBefore(weekStart) && !d.isAfter(weekEnd)
                }
                val label = if (weeksBack == 0) {
                    "Actual"
                } else {
                    weekStart.format(esMonthFmt).replace(".", "")
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                }
                label to count
            }

            // RIR 0..5 Distribution from real logged sets
            val countsByRir = completedLogs.groupingBy { it.rir.coerceIn(0, 5) }.eachCount()
            val rirDistribution = (0..5).map { rir -> rir to (countsByRir[rir] ?: 0) }

            var streakWeeks = 0
            for (weeksBack in 0..12) {
                val weekEnd = today.minusDays((weeksBack * 7).toLong())
                val weekStart = weekEnd.minusDays(6)
                val active = sessionsAsc.any { s ->
                    val d = Instant.ofEpochMilli(s.finishedAtMillis).atZone(zone).toLocalDate()
                    !d.isBefore(weekStart) && !d.isAfter(weekEnd)
                }
                if (active) streakWeeks += 1 else break
            }

            val sessionById = sessionsAsc.associateBy { it.id }
            val logsByExercise = completedLogs.groupBy { it.exerciseId }
            val priorityIds = listOf(
                "ex_barbell_bench_press",
                "ex_back_squat",
                "ex_rdl_barbell",
                "ex_ohp_barbell",
                "ex_pullups"
            )

            val progressions = exercises.map { ex ->
                val exLogs = logsByExercise[ex.id].orEmpty()
                val bySession = exLogs.groupBy { it.sessionId }
                val points = bySession.mapNotNull { (sId, sets) ->
                    val session = sessionById[sId] ?: return@mapNotNull null
                    val bestSet = sets.maxByOrNull { set ->
                        val wKg = if (set.unit.equals("LBS", ignoreCase = true)) set.weight * LBS_TO_KG else set.weight
                        if (ex.trackingType == "TIME_SECONDS") set.timeSeconds.toDouble() else wKg
                    } ?: return@mapNotNull null

                    val metricVal = if (ex.trackingType == "TIME_SECONDS") {
                        bestSet.timeSeconds.toDouble()
                    } else if (bestSet.unit.equals("LBS", ignoreCase = true)) {
                        bestSet.weight * LBS_TO_KG
                    } else {
                        bestSet.weight
                    }

                    val date = Instant.ofEpochMilli(session.finishedAtMillis).atZone(zone).toLocalDate()
                    WeightProgressionPoint(
                        label = date.format(shortFmt),
                        weightKg = metricVal,
                        reps = bestSet.reps,
                        timestampMillis = session.finishedAtMillis
                    )
                }.sortedBy { it.timestampMillis }

                ExerciseProgressionModel(
                    exerciseId = ex.id,
                    exerciseName = ex.name,
                    drawable = ex.drawable,
                    category = ex.category,
                    primaryMuscles = ex.primaryMuscles,
                    trackingType = ex.trackingType,
                    currentMaxKg = points.maxOfOrNull { it.weightKg } ?: 0.0,
                    points = points
                )
            }.sortedWith(
                compareByDescending<ExerciseProgressionModel> { it.points.isNotEmpty() }
                    .thenBy { idx ->
                        val p = priorityIds.indexOf(idx.exerciseId)
                        if (p >= 0) p else 999
                    }
                    .thenBy { it.exerciseName }
            )

            val history = sessionsDesc.map { it.toFinishedDetail(coverMap, unit) }

            EvolutionAnalytics(
                preferredUnit = unit,
                totalSessions30d = sessions30d.size,
                totalVolume30dKg = sessions30d.sumOf { it.totalVolumeKg },
                activeStreakWeeks = streakWeeks,
                totalPrs30d = sessions30d.sumOf { it.prCount },
                sessionVolumePoints = sessionVolumePoints,
                weeklyVolumePoints = weeklyVolumePoints,
                rirDistribution = rirDistribution,
                weeklyFrequencyCounts = weeklyFrequencyCounts,
                exerciseProgressions = progressions,
                history = history
            )
        }
    }

    override fun observeDevSampleSessionCount(): Flow<Int> {
        return dao.observeDevSampleSessionCount()
    }

    override suspend fun setActiveRoutine(routineId: String) {
        dao.setActiveRoutine(routineId)
    }

    override suspend fun loadRoutineForEditor(routineId: String): RoutineCardModel? {
        val routine = dao.getRoutineById(routineId) ?: return null
        val block = dao.getBlocksForRoutine(routineId).firstOrNull()
        val blockExercises = block?.let { dao.getRoutineExercisesForBlock(it.id) }.orEmpty()
        val cover = block?.let { dao.getCoverById(it.coverId) }
        val exercisesMap = dao.getAllExercises().associateBy { it.id }

        val summaries = blockExercises.mapNotNull { rx ->
            val ex = exercisesMap[rx.exerciseId] ?: return@mapNotNull null
            RoutineExerciseSummary(
                exerciseId = ex.id,
                name = ex.name,
                drawable = ex.drawable,
                sets = rx.sets,
                repRange = rx.repRange,
                targetRir = rx.targetRir,
                restSeconds = rx.restSeconds,
                modifier = rx.modifier.ifBlank { ex.defaultModifier }
            )
        }

        return RoutineCardModel(
            id = routine.id,
            name = routine.name,
            description = routine.description,
            isActive = routine.isActive,
            isBase = routine.isBase,
            rotationOrder = routine.rotationOrder,
            weekCycle = routine.weekCycle,
            blockId = block?.id.orEmpty(),
            blockType = block?.blockType ?: "CUSTOM",
            coverId = block?.coverId ?: "cover_fullbody",
            coverDrawable = cover?.drawable ?: block?.coverId ?: "cover_fullbody",
            coverTitle = cover?.name ?: routine.name,
            exerciseCount = summaries.size,
            totalSets = summaries.sumOf { it.sets },
            exercisesPreview = summaries
        )
    }

    override suspend fun saveRoutineEdits(
        routineId: String?,
        name: String,
        description: String,
        coverId: String,
        exercises: List<RoutineExerciseSummary>
    ): String {
        val existing = routineId?.let { dao.getRoutineById(it) }
        val finalRoutineId = existing?.id ?: "routine_custom_${UUID.randomUUID().toString().take(8)}"
        val existingBlock = existing?.let { dao.getBlocksForRoutine(it.id).firstOrNull() }
        val finalBlockId = existingBlock?.id ?: "block_$finalRoutineId"
        val nextOrder = existing?.rotationOrder ?: (dao.getAllRoutinesOnce().maxOfOrNull { it.rotationOrder } ?: 8) + 1

        database.withTransaction {
            dao.insertRoutine(
                RoutineEntity(
                    id = finalRoutineId,
                    name = name.ifBlank { "Rutina Personalizada" },
                    description = description.ifBlank { "Sesión personalizada Beast Mode." },
                    isActive = existing?.isActive ?: false,
                    isTemplate = existing?.isTemplate ?: false,
                    isBase = existing?.isBase ?: false,
                    rotationOrder = nextOrder,
                    weekCycle = existing?.weekCycle
                )
            )
            dao.insertRoutineBlock(
                RoutineBlockEntity(
                    id = finalBlockId,
                    routineId = finalRoutineId,
                    dayIndex = existingBlock?.dayIndex ?: 1,
                    name = name.ifBlank { "Rutina Personalizada" },
                    blockType = existingBlock?.blockType ?: "CUSTOM",
                    coverId = coverId
                )
            )
            val newItems = exercises.mapIndexed { index, item ->
                RoutineExerciseEntity(
                    blockId = finalBlockId,
                    exerciseId = item.exerciseId,
                    orderIndex = index,
                    sets = item.sets.coerceIn(1, 15),
                    repRange = item.repRange.ifBlank { "8-12" },
                    targetRir = item.targetRir.coerceIn(0, 5),
                    restSeconds = item.restSeconds.coerceIn(15, 600),
                    modifier = item.modifier
                )
            }
            dao.replaceBlockExercises(finalBlockId, newItems)
        }
        return finalRoutineId
    }

    override suspend fun deleteCustomRoutine(routineId: String) {
        dao.deleteCustomRoutineById(routineId)
    }

    override suspend fun updateUserSettings(transform: (UserSettings) -> UserSettings) {
        val currentEntity = dao.getUserProfileOnce() ?: return
        val currentGym = dao.getGymByIdOnce(currentEntity.activeGymId)
        val updated = transform(currentEntity.toUserSettings(currentGym))
        uiPrefs.edit()
            .putString(KEY_HAPTIC_INTENSITY, updated.hapticIntensity)
            .putString(KEY_SOUND_TONE, updated.soundTone)
            .putInt(KEY_STANDBY_TIMEOUT, updated.standbyTimeoutSeconds)
            .apply()
        com.beastmode.gym.ui.util.HapticHelper.setGlobalIntensity(updated.hapticIntensity)
        _extraPrefsVersionFlow.value += 1

        dao.insertUserProfile(
            currentEntity.copy(
                name = updated.name,
                bodyWeight = updated.bodyWeight,
                preferredUnit = updated.preferredUnit,
                focus = updated.focus,
                kgIncrement = updated.kgIncrement,
                lbsIncrement = updated.lbsIncrement,
                autoStartRest = updated.autoStartRest,
                hapticFeedback = updated.hapticFeedback,
                soundEffects = updated.soundEffects,
                keepScreenOn = updated.keepScreenOn,
                sleepBehavior = updated.sleepBehavior,
                showRir = true,
                defaultRestSeconds = updated.defaultRestSeconds,
                quickExerciseUnitSwitch = true,
                weeklyPattern = updated.weeklyPattern,
                activeGymId = updated.activeGymId
            )
        )
    }

    override suspend fun selectActiveGym(gymId: String) {
        updateUserSettings { it.copy(activeGymId = gymId) }
    }

    override suspend fun createOrSelectGym(name: String): String {
        val gymId = "gym_${UUID.randomUUID().toString().take(8)}"
        val currentProfile = dao.getUserProfileOnce()
        val baseEquipment = currentProfile?.let { dao.getGymByIdOnce(it.activeGymId)?.availableEquipment }
            .orEmpty()
        dao.insertGym(
            GymEntity(
                id = gymId,
                name = name.ifBlank { "Nuevo Gimnasio" },
                availableEquipment = baseEquipment
            )
        )
        if (currentProfile != null) {
            dao.insertUserProfile(currentProfile.copy(activeGymId = gymId))
        }
        return gymId
    }

    override suspend fun renameGym(gymId: String, newName: String) {
        val gym = dao.getGymByIdOnce(gymId) ?: return
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            dao.insertGym(gym.copy(name = trimmed))
        }
    }

    override suspend fun toggleGymEquipment(gymId: String, equipmentId: String) {
        val gym = dao.getGymByIdOnce(gymId) ?: return
        val current = gym.availableEquipment.toMutableSet()
        if (!current.add(equipmentId)) {
            current.remove(equipmentId)
        }
        dao.insertGym(gym.copy(availableEquipment = current.toList()))
    }

    override suspend fun loadWorkoutSessionPlan(routineId: String): WorkoutSessionPlan? {
        ensureSeeded()
        val profile = dao.getUserProfileOnce() ?: return null
        val routine = dao.getRoutineById(routineId) ?: return null
        val block = dao.getBlocksForRoutine(routineId).firstOrNull() ?: return null
        val cover = dao.getCoverById(block.coverId)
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
            coverDrawable = cover?.drawable ?: block.coverId,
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

    override suspend fun loadExerciseHistoryTables(exerciseId: String): List<ExerciseHistorySessionTable> {
        val logs = dao.getCompletedLogsForExercise(exerciseId)
        if (logs.isEmpty()) return emptyList()
        val sessionsById = dao.getAllSessionsAscOnce().associateBy { it.id }

        return logs.groupBy { it.sessionId }
            .mapNotNull { (sId, sLogs) ->
                val session = sessionsById[sId] ?: return@mapNotNull null
                ExerciseHistorySessionTable(
                    sessionId = sId,
                    routineName = session.routineName,
                    finishedAtMillis = session.finishedAtMillis,
                    rows = sLogs.sortedBy { it.setNumber }.map { l ->
                        ExerciseHistoryRow(
                            setNumber = l.setNumber,
                            weight = l.weight,
                            unit = l.unit,
                            reps = l.reps,
                            timeSeconds = l.timeSeconds,
                            rir = l.rir,
                            trackingType = l.trackingType,
                            modifier = l.modifier
                        )
                    }
                )
            }
            .sortedByDescending { it.finishedAtMillis }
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
        var prCount = 0
        val logsToInsert = mutableListOf<SetLogEntity>()

        exercises.forEach { ex ->
            val previousMax = dao.getMaxCompletedWeightForExercise(ex.exerciseId) ?: 0.0
            var exBestKg = 0.0

            ex.sets.forEach { set ->
                if (set.isCompleted) {
                    completedSetsCount += 1
                    val weightKg = if (set.unit.equals("LBS", ignoreCase = true)) {
                        set.weight * LBS_TO_KG
                    } else {
                        set.weight
                    }
                    if (weightKg > exBestKg) exBestKg = weightKg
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
                        rir = set.rir.coerceIn(0, 5),
                        targetRir = ex.targetRir,
                        isCompleted = set.isCompleted
                    )
                )
            }

            if (exBestKg > previousMax && exBestKg > 0.0) {
                prCount += 1
            }
        }

        val recentSessions = dao.getAllSessionsAscOnce()
        val hadRecent = recentSessions.any { s ->
            ChronoUnit.DAYS.between(
                Instant.ofEpochMilli(s.finishedAtMillis).atZone(ZoneId.systemDefault()).toLocalDate(),
                LocalDate.now()
            ) <= 4
        }

        val achievements = buildList {
            if (hadRecent || existingSessions == 0) add("Racha activa")
            if (prCount > 0) add("Nuevo PR")
            if (totalVolumeKg >= 6_000.0) add("Volumen bestia")
            if (completedSetsCount >= 12) add("Disciplina 100%")
            if (isEmpty()) add("Misión cumplida")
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
                completionCoverId = chosenCover.id,
                prCount = prCount,
                achievements = achievements,
                isDevSample = false
            )
        )

        if (logsToInsert.isNotEmpty()) {
            dao.insertSetLogs(logsToInsert.map { it.copy(sessionId = sessionId) })
        }

        return sessionId
    }

    override suspend fun getFinishedWorkoutDetail(sessionId: Long): FinishedWorkoutDetail? {
        val session = dao.getWorkoutSessionById(sessionId) ?: return null
        val profile = dao.getUserProfileOnce()
        val cover = dao.getCoverById(session.completionCoverId)
        val coverMap = if (cover != null) mapOf(cover.id to cover) else emptyMap()
        return session.toFinishedDetail(coverMap, profile?.preferredUnit ?: "KG")
    }

    override suspend fun loadCompletedSessionWithSets(sessionId: Long): CompletedSessionWithSets? {
        val detail = getFinishedWorkoutDetail(sessionId) ?: return null
        val rawLogs = dao.getSetLogsForSession(sessionId)
        val mapped = rawLogs.map {
            LoggedSetDetail(
                id = it.id,
                exerciseId = it.exerciseId,
                exerciseName = it.exerciseName,
                setNumber = it.setNumber,
                modifier = it.modifier,
                trackingType = it.trackingType,
                weight = it.weight,
                unit = it.unit,
                reps = it.reps,
                timeSeconds = it.timeSeconds,
                rir = it.rir,
                targetRir = it.targetRir,
                isCompleted = it.isCompleted
            )
        }
        return CompletedSessionWithSets(summary = detail, sets = mapped)
    }

    override suspend fun updateCompletedSessionSets(sessionId: Long, sets: List<LoggedSetDetail>) {
        val existing = dao.getWorkoutSessionById(sessionId) ?: return
        val bodyWeight = dao.getUserProfileOnce()?.bodyWeight ?: 80.0
        var totalVolKg = 0.0
        var completedCount = 0

        val entities = sets.map { s ->
            if (s.isCompleted) {
                completedCount += 1
                val wKg = if (s.unit.equals("LBS", ignoreCase = true)) s.weight * LBS_TO_KG else s.weight
                totalVolKg += when (s.trackingType) {
                    "WEIGHT_REPS" -> wKg * s.reps
                    "BODYWEIGHT_OPTIONAL_LOAD" -> (bodyWeight + wKg) * s.reps
                    "DISTANCE_OR_TIME_LOAD" -> wKg
                    else -> 0.0
                }
            }
            SetLogEntity(
                sessionId = sessionId,
                exerciseId = s.exerciseId,
                exerciseName = s.exerciseName,
                setNumber = s.setNumber,
                modifier = s.modifier,
                trackingType = s.trackingType,
                weight = s.weight,
                unit = s.unit,
                reps = s.reps,
                timeSeconds = s.timeSeconds,
                rir = s.rir.coerceIn(0, 5),
                targetRir = s.targetRir,
                isCompleted = s.isCompleted
            )
        }

        database.withTransaction {
            dao.deleteSetLogsForSession(sessionId)
            if (entities.isNotEmpty()) {
                dao.insertSetLogs(entities)
            }
            dao.updateWorkoutSession(
                existing.copy(
                    totalVolumeKg = totalVolKg,
                    completedSetsCount = completedCount
                )
            )
        }
    }

    override suspend fun deleteWorkoutSession(sessionId: Long) {
        dao.deleteWorkoutSessionById(sessionId)
    }

    override suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val dto = BeastModeBackupDto(
            exportedAtMillis = System.currentTimeMillis(),
            userProfile = dao.getUserProfileOnce(),
            gyms = dao.getAllGymsOnce(),
            routines = dao.getAllRoutinesOnce(),
            routineBlocks = dao.getAllBlocksOnce(),
            routineExercises = dao.getAllRoutineExercisesOnce(),
            workoutSessions = dao.getAllSessionsAscOnce().filter { !it.isDevSample },
            setLogs = dao.getAllSetLogsOnce()
        )
        gson.toJson(dto)
    }

    override suspend fun importBackupJson(json: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val dto = gson.fromJson(json, BeastModeBackupDto::class.java) ?: return@runCatching false
            database.withTransaction {
                dto.userProfile?.let { dao.insertUserProfile(it) }
                if (dto.gyms.isNotEmpty()) dao.insertGyms(dto.gyms)
                if (dto.routines.isNotEmpty()) {
                    dao.insertRoutines(dto.routines)
                    dao.insertRoutineBlocks(dto.routineBlocks)
                    dto.routineBlocks.forEach { block ->
                        dao.deleteRoutineExercisesForBlock(block.id)
                    }
                    dao.insertRoutineExercises(dto.routineExercises)
                }
                if (dto.workoutSessions.isNotEmpty()) {
                    dao.deleteAllSessions()
                    val logsByOldSession = dto.setLogs.groupBy { it.sessionId }
                    dto.workoutSessions.forEach { oldSession ->
                        val newId = dao.insertWorkoutSession(oldSession.copy(id = 0))
                        val logs = logsByOldSession[oldSession.id].orEmpty().map {
                            it.copy(id = 0, sessionId = newId)
                        }
                        if (logs.isNotEmpty()) dao.insertSetLogs(logs)
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    override suspend fun generateDevSampleData() {
        devSeeder.generateOneMonthSampleData(resetClearedFlag = true)
    }

    override suspend fun clearDevSampleData() {
        devSeeder.clearSampleData()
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
            val rawWeight = prev?.weight ?: defaultWeight
            val prevUnit = prev?.unit ?: "KG"
            val convertedWeight = if (!prevUnit.equals(preferredUnit, ignoreCase = true)) {
                val factor = if (preferredUnit.equals("LBS", ignoreCase = true)) KG_TO_LBS else LBS_TO_KG
                kotlin.math.round(rawWeight * factor * 2.0) / 2.0
            } else {
                rawWeight
            }

            WorkoutSetInput(
                setNumber = setNumber,
                weight = convertedWeight,
                unit = preferredUnit,
                reps = prev?.reps ?: defaultReps,
                timeSeconds = prev?.timeSeconds ?: defaultTime,
                rir = (prev?.rir ?: targetRir).coerceIn(0, 5),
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

        val usesPlates = entity.requiredEquipment.any { it in PLATE_LOADED_EQUIPMENT }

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
            activeUnit = preferredUnit,
            usesPlates = usesPlates,
            swapOptions = swapOptions,
            sets = sets
        )
    }

    private fun WorkoutSessionEntity.toFinishedDetail(
        coverMap: Map<String, CoverEntity>,
        preferredUnit: String
    ): FinishedWorkoutDetail {
        val cover = coverMap[completionCoverId]
        return FinishedWorkoutDetail(
            sessionId = id,
            routineId = routineId,
            routineName = routineName,
            finishedAtMillis = finishedAtMillis,
            durationSeconds = durationSeconds,
            totalVolumeKg = totalVolumeKg,
            preferredUnit = preferredUnit,
            completedSetsCount = completedSetsCount,
            completionCoverDrawable = cover?.drawable ?: completionCoverId,
            completionCoverTitle = cover?.name ?: "Bestia Desatada",
            prCount = prCount,
            achievements = achievements.ifEmpty { listOf("Misión cumplida") }
        )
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
        val hapticInt = uiPrefs.getString(KEY_HAPTIC_INTENSITY, "STRONG") ?: "STRONG"
        val tone = uiPrefs.getString(KEY_SOUND_TONE, "PULSE") ?: "PULSE"
        val standby = uiPrefs.getInt(KEY_STANDBY_TIMEOUT, 30)
        com.beastmode.gym.ui.util.HapticHelper.setGlobalIntensity(hapticInt)
        return UserSettings(
            name = name,
            bodyWeight = bodyWeight,
            preferredUnit = preferredUnit,
            focus = focus,
            kgIncrement = kgIncrement,
            lbsIncrement = lbsIncrement,
            autoStartRest = autoStartRest,
            hapticFeedback = hapticFeedback,
            hapticIntensity = hapticInt,
            soundEffects = soundEffects,
            soundTone = tone,
            keepScreenOn = keepScreenOn,
            sleepBehavior = sleepBehavior,
            standbyTimeoutSeconds = standby,
            showRir = true,
            defaultRestSeconds = defaultRestSeconds,
            quickExerciseUnitSwitch = true,
            weeklyPattern = if (weeklyPattern == "2-1-3-1") "2-1-3-1" else "3-1-2-1",
            activeGymId = activeGymId,
            activeGymName = gym?.name ?: "Mi Gimnasio"
        )
    }

    companion object {
        private const val LBS_TO_KG = 0.45359237
        private const val KG_TO_LBS = 2.20462262
        private const val UI_PREFS_NAME = "beastmode_ui_v4_prefs"
        private const val KEY_WEEK_CYCLE = "active_week_cycle"
        private const val KEY_HAPTIC_INTENSITY = "haptic_intensity"
        private const val KEY_SOUND_TONE = "sound_tone"
        private const val KEY_STANDBY_TIMEOUT = "standby_timeout_sec"
        private val PLATE_LOADED_EQUIPMENT = setOf(
            "eq_olympic_barbell",
            "eq_ez_bar",
            "eq_leg_press_45",
            "eq_hack_squat"
        )
    }
}
