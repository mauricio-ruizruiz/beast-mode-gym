package com.beastmode.gym.data.local.seed

import android.content.Context
import androidx.room.withTransaction
import com.beastmode.gym.BuildConfig
import com.beastmode.gym.data.local.BeastModeDatabase
import com.beastmode.gym.data.local.entity.SetLogEntity
import com.beastmode.gym.data.local.entity.WorkoutSessionEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Generates 1 month of realistic progressive PPLUL workout history strictly in DEBUG builds,
 * aligned with calendar weekdays (Mon/Tue/Wed + Fri/Sat) up through yesterday so earlier days
 * of the current week display Completed Finish cards, Thu/Sun display Rest cards, and Today is ready to train.
 */
class DevDataSeeder(
    private val context: Context,
    private val database: BeastModeDatabase
) {
    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    suspend fun ensureSeededOnDebugStartup() {
        if (!BuildConfig.DEBUG) return
        val manuallyCleared = prefs.getBoolean(KEY_MANUALLY_CLEARED, false)
        if (manuallyCleared) return

        val dao = database.beastModeDao()
        if (dao.getSessionCount() > 0) return

        generateOneMonthSampleData(resetClearedFlag = false)
    }

    suspend fun generateOneMonthSampleData(resetClearedFlag: Boolean = true) {
        if (!BuildConfig.DEBUG) return
        if (resetClearedFlag) {
            prefs.edit().putBoolean(KEY_MANUALLY_CLEARED, false).apply()
        }

        val dao = database.beastModeDao()
        val profile = dao.getUserProfileOnce() ?: return
        val baseRoutines = dao.getBaseRoutinesOrdered()
        if (baseRoutines.size < 5) return

        val allBlocks = dao.getAllBlocksOnce().groupBy { it.routineId }
        val allBlockExercises = dao.getAllRoutineExercisesOnce().groupBy { it.blockId }
        val exercisesById = dao.getAllExercises().associateBy { it.id }
        val completionCovers = dao.getCompletionCovers().ifEmpty { return }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startDate = today.minusDays(29)

        // Map weekday to base routine index in 3-1-2-1 weekly schedule (Thu & Sun are Rest days)
        fun routineIndexForDay(dayOfWeek: DayOfWeek): Int? {
            return when (dayOfWeek) {
                DayOfWeek.MONDAY -> 0       // Push
                DayOfWeek.TUESDAY -> 1      // Pull
                DayOfWeek.WEDNESDAY -> 2    // Legs
                DayOfWeek.THURSDAY -> null  // Rest 1
                DayOfWeek.FRIDAY -> 3       // Torso
                DayOfWeek.SATURDAY -> 4     // Pierna + Híbrido
                DayOfWeek.SUNDAY -> null    // Rest 2
            }
        }

        val scheduledDates = mutableListOf<Pair<LocalDate, Int>>()
        var cursor = startDate
        // Populate up to yesterday so today starts pending (while earlier days this week show Completed Finish!)
        while (cursor.isBefore(today)) {
            val rIdx = routineIndexForDay(cursor.dayOfWeek)
            if (rIdx != null) {
                scheduledDates.add(cursor to rIdx)
            }
            cursor = cursor.plusDays(1)
        }

        val runningMaxWeight = mutableMapOf<String, Double>()
        val routineCycleCount = mutableMapOf<Int, Int>()

        database.withTransaction {
            dao.deleteDevSampleSessions()

            scheduledDates.forEachIndexed { sessionIndex, (date, routineIndex) ->
                val cycleIndex = routineCycleCount.getOrDefault(routineIndex, 0)
                routineCycleCount[routineIndex] = cycleIndex + 1

                val routine = baseRoutines[routineIndex]
                val block = allBlocks[routine.id]?.firstOrNull() ?: return@forEachIndexed
                val routineExercises = allBlockExercises[block.id].orEmpty()

                val durationSeconds = 2880 + ((sessionIndex * 137) % 960)
                val finishedMillis = date.atTime(LocalTime.of(18, 30)).atZone(zone).toInstant().toEpochMilli()
                val startedMillis = finishedMillis - (durationSeconds * 1000L)

                var totalVolumeKg = 0.0
                var completedSets = 0
                var sessionPrs = 0
                val logs = mutableListOf<SetLogEntity>()

                routineExercises.forEach { rx ->
                    val ex = exercisesById[rx.exerciseId] ?: return@forEach
                    val baseWeight = startingDevWeightKg(ex.id)
                    val stepPerCycle = progressionStepKg(ex.id)
                    val targetWeight = baseWeight + (cycleIndex * stepPerCycle)
                    val targetReps = parseMidReps(rx.repRange)
                    val targetTime = parseTimeSeconds(rx.repRange)

                    val prevMax = runningMaxWeight[ex.id] ?: 0.0
                    if (targetWeight > prevMax && targetWeight > 0.0 && cycleIndex >= 1) {
                        sessionPrs += 1
                    }
                    if (targetWeight > prevMax) {
                        runningMaxWeight[ex.id] = targetWeight
                    }

                    for (setNum in 1..rx.sets) {
                        val repsForSet = (targetReps - (if (setNum == rx.sets && rx.sets >= 4) 1 else 0))
                            .coerceAtLeast(1)
                        completedSets += 1
                        totalVolumeKg += when (ex.trackingType) {
                            "WEIGHT_REPS" -> targetWeight * repsForSet
                            "BODYWEIGHT_OPTIONAL_LOAD" -> (profile.bodyWeight + targetWeight) * repsForSet
                            "DISTANCE_OR_TIME_LOAD" -> targetWeight
                            else -> 0.0
                        }
                        logs.add(
                            SetLogEntity(
                                sessionId = 0L,
                                exerciseId = ex.id,
                                exerciseName = ex.name,
                                setNumber = setNum,
                                modifier = rx.modifier,
                                trackingType = ex.trackingType,
                                weight = targetWeight,
                                unit = "KG",
                                reps = if (ex.trackingType == "TIME_SECONDS") 0 else repsForSet,
                                timeSeconds = targetTime,
                                targetRir = rx.targetRir,
                                isCompleted = true
                            )
                        )
                    }
                }

                val badges = buildList {
                    add("Racha activa")
                    if (sessionPrs > 0) add("Nuevo PR")
                    if (totalVolumeKg >= 8_500.0) add("Volumen bestia")
                    if (size < 2) add("Disciplina 100%")
                }

                val cover = completionCovers[sessionIndex % completionCovers.size]
                val sessionId = dao.insertWorkoutSession(
                    WorkoutSessionEntity(
                        routineId = routine.id,
                        blockId = block.id,
                        routineName = routine.name,
                        startedAtMillis = startedMillis,
                        finishedAtMillis = finishedMillis,
                        durationSeconds = durationSeconds,
                        totalVolumeKg = totalVolumeKg,
                        completedSetsCount = completedSets,
                        completionCoverId = cover.id,
                        prCount = sessionPrs,
                        achievements = badges,
                        isDevSample = true
                    )
                )

                dao.insertSetLogs(logs.map { it.copy(sessionId = sessionId) })
            }

            val todayRoutineIdx = routineIndexForDay(today.dayOfWeek) ?: 0
            dao.setActiveRoutine(baseRoutines[todayRoutineIdx].id)
        }
    }

    suspend fun clearSampleData() {
        if (!BuildConfig.DEBUG) return
        prefs.edit().putBoolean(KEY_MANUALLY_CLEARED, true).apply()
        database.beastModeDao().deleteDevSampleSessions()
    }

    private fun startingDevWeightKg(exerciseId: String): Double {
        return when (exerciseId) {
            "ex_barbell_bench_press" -> 75.0
            "ex_incline_db_press" -> 26.0
            "ex_dips" -> 10.0
            "ex_lateral_raise_cable" -> 10.0
            "ex_rope_tricep_pushdown" -> 25.0
            "ex_pullups" -> 5.0
            "ex_barbell_row" -> 70.0
            "ex_cable_seated_row_vbar" -> 60.0
            "ex_facepull" -> 22.5
            "ex_ez_bar_curl" -> 30.0
            "ex_back_squat" -> 100.0
            "ex_rdl_barbell" -> 95.0
            "ex_leg_press_45" -> 160.0
            "ex_seated_leg_curl" -> 50.0
            "ex_standing_calf_raise" -> 70.0
            "ex_ohp_barbell" -> 47.5
            "ex_lat_pulldown_wide" -> 65.0
            "ex_machine_chest_press" -> 70.0
            "ex_archer_row" -> 0.0
            "ex_lateral_raise_db" -> 12.0
            "ex_overhead_rope_extension" -> 22.5
            "ex_dumbbell_curl" -> 14.0
            "ex_bulgarian_split_squat" -> 20.0
            "ex_hyperextension" -> 10.0
            "ex_leg_extension" -> 55.0
            "ex_cable_woodchopper" -> 20.0
            "ex_kettlebell_swing" -> 24.0
            "ex_kettlebell_farmers_walk" -> 28.0
            else -> 20.0
        }
    }

    private fun progressionStepKg(exerciseId: String): Double {
        return when (exerciseId) {
            "ex_back_squat", "ex_rdl_barbell" -> 3.75
            "ex_leg_press_45" -> 10.0
            "ex_barbell_bench_press", "ex_barbell_row", "ex_cable_seated_row_vbar",
            "ex_lat_pulldown_wide", "ex_machine_chest_press", "ex_standing_calf_raise" -> 2.5
            "ex_ohp_barbell", "ex_pullups", "ex_dips", "ex_ez_bar_curl" -> 2.0
            "ex_archer_row" -> 0.0
            else -> 1.25
        }
    }

    private fun parseMidReps(repRange: String): Int {
        if (repRange.endsWith("s", ignoreCase = true)) return 0
        val parts = repRange.split("-").mapNotNull { it.trim().filter(Char::isDigit).toIntOrNull() }
        return when {
            parts.size >= 2 -> (parts[0] + parts[1]) / 2
            parts.size == 1 -> parts[0]
            else -> 10
        }
    }

    private fun parseTimeSeconds(repRange: String): Int {
        if (!repRange.endsWith("s", ignoreCase = true)) return 45
        return repRange.filter(Char::isDigit).toIntOrNull() ?: 40
    }

    companion object {
        private const val PREFS_NAME = "beastmode_dev_prefs"
        private const val KEY_MANUALLY_CLEARED = "dev_sample_manually_cleared"
    }
}
