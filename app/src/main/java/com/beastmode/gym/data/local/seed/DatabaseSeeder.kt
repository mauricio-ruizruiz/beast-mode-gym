package com.beastmode.gym.data.local.seed

import android.content.Context
import androidx.room.withTransaction
import com.beastmode.gym.data.local.BeastModeDatabase
import com.beastmode.gym.data.local.entity.CoverEntity
import com.beastmode.gym.data.local.entity.EquipmentEntity
import com.beastmode.gym.data.local.entity.ExerciseEntity
import com.beastmode.gym.data.local.entity.GymEntity
import com.beastmode.gym.data.local.entity.RoutineBlockEntity
import com.beastmode.gym.data.local.entity.RoutineEntity
import com.beastmode.gym.data.local.entity.RoutineExerciseEntity
import com.beastmode.gym.data.local.entity.UserProfileEntity
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Populates Room from assets/beastmode_seed.json on first launch or whenever the database is empty.
 */
class DatabaseSeeder(
    private val context: Context,
    private val database: BeastModeDatabase
) {
    private val mutex = Mutex()
    private val gson = Gson()

    suspend fun ensureSeeded() {
        mutex.withLock {
            val dao = database.beastModeDao()
            if (dao.getRoutineCount() > 0 && dao.getUserProfileOnce() != null) {
                return
            }

            val seed = withContext(Dispatchers.IO) {
                context.assets.open(SEED_ASSET_NAME).bufferedReader().use { reader ->
                    gson.fromJson(reader, SeedRootDto::class.java)
                }
            }

            database.withTransaction {
                val u = seed.defaultUser
                dao.insertUserProfile(
                    UserProfileEntity(
                        id = 1,
                        name = u.name,
                        bodyWeight = u.bodyWeight,
                        preferredUnit = u.preferredUnit,
                        focus = u.focus,
                        kgIncrement = u.kgIncrement,
                        lbsIncrement = u.lbsIncrement,
                        autoStartRest = u.autoStartRest,
                        hapticFeedback = u.hapticFeedback,
                        keepScreenOn = u.keepScreenOn,
                        showRir = u.showRir,
                        defaultRestSeconds = u.defaultRestSeconds,
                        quickExerciseUnitSwitch = u.quickExerciseUnitSwitch,
                        weeklyPattern = u.weeklyPattern,
                        activeGymId = u.activeGymId
                    )
                )

                val allCovers = seed.covers.map {
                    CoverEntity(
                        id = it.id,
                        name = it.name,
                        drawable = it.drawable,
                        isCompletionCover = false
                    )
                } + seed.completionCovers.map {
                    CoverEntity(
                        id = it.id,
                        name = it.name,
                        drawable = it.drawable,
                        isCompletionCover = true
                    )
                }
                dao.insertCovers(allCovers)

                dao.insertEquipment(
                    seed.equipmentCatalog.map {
                        EquipmentEntity(
                            id = it.id,
                            name = it.name,
                            category = it.category,
                            drawable = it.id
                        )
                    }
                )

                dao.insertGyms(
                    seed.gyms.map {
                        GymEntity(
                            id = it.id,
                            name = it.name,
                            availableEquipment = it.availableEquipment
                        )
                    }
                )

                dao.insertExercises(
                    seed.exercises.map {
                        ExerciseEntity(
                            id = it.id,
                            name = it.name,
                            drawable = it.drawable,
                            category = it.category,
                            primaryMuscles = it.primaryMuscles,
                            secondaryMuscles = it.secondaryMuscles,
                            movementType = it.movementType,
                            trackingType = it.trackingType,
                            defaultRestSeconds = it.defaultRestSeconds,
                            requiredEquipment = it.requiredEquipment,
                            defaultModifier = it.defaultModifier,
                            compatibleModifiers = it.compatibleModifiers,
                            swapIds = it.swapIds
                        )
                    }
                )

                dao.insertRoutines(
                    seed.routines.map {
                        RoutineEntity(
                            id = it.id,
                            name = it.name,
                            description = it.description,
                            isActive = it.isActive,
                            isTemplate = it.isTemplate,
                            isBase = it.isBase,
                            rotationOrder = it.rotationOrder
                        )
                    }
                )

                val blocks = mutableListOf<RoutineBlockEntity>()
                val routineExercises = mutableListOf<RoutineExerciseEntity>()

                seed.routines.forEach { routine ->
                    routine.blocks.forEach { block ->
                        blocks.add(
                            RoutineBlockEntity(
                                id = block.id,
                                routineId = routine.id,
                                dayIndex = block.dayIndex,
                                name = block.name,
                                blockType = block.blockType,
                                coverId = block.coverId
                            )
                        )
                        block.exercises.forEachIndexed { index, ex ->
                            routineExercises.add(
                                RoutineExerciseEntity(
                                    blockId = block.id,
                                    exerciseId = ex.exerciseId,
                                    orderIndex = index,
                                    sets = ex.sets,
                                    repRange = ex.repRange,
                                    targetRir = ex.targetRir,
                                    restSeconds = ex.restSeconds,
                                    modifier = ex.modifier
                                )
                            )
                        }
                    }
                }

                dao.insertRoutineBlocks(blocks)
                dao.insertRoutineExercises(routineExercises)
            }
        }
    }

    companion object {
        private const val SEED_ASSET_NAME = "beastmode_seed.json"
    }
}
