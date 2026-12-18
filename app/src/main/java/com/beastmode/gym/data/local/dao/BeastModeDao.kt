package com.beastmode.gym.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.beastmode.gym.data.local.entity.CoverEntity
import com.beastmode.gym.data.local.entity.EquipmentEntity
import com.beastmode.gym.data.local.entity.ExerciseEntity
import com.beastmode.gym.data.local.entity.GymEntity
import com.beastmode.gym.data.local.entity.RoutineBlockEntity
import com.beastmode.gym.data.local.entity.RoutineEntity
import com.beastmode.gym.data.local.entity.RoutineExerciseEntity
import com.beastmode.gym.data.local.entity.SetLogEntity
import com.beastmode.gym.data.local.entity.UserProfileEntity
import com.beastmode.gym.data.local.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BeastModeDao {

    // User Profile
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun observeUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getUserProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(profile: UserProfileEntity)

    // Gyms
    @Query("SELECT * FROM gyms WHERE id = :gymId LIMIT 1")
    fun observeGymById(gymId: String): Flow<GymEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGyms(gyms: List<GymEntity>)

    // Equipment
    @Query("SELECT * FROM equipment")
    fun observeAllEquipment(): Flow<List<EquipmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEquipment(items: List<EquipmentEntity>)

    // Covers
    @Query("SELECT * FROM covers")
    fun observeAllCovers(): Flow<List<CoverEntity>>

    @Query("SELECT * FROM covers WHERE isCompletionCover = 1 ORDER BY id ASC")
    suspend fun getCompletionCovers(): List<CoverEntity>

    @Query("SELECT * FROM covers WHERE id = :id LIMIT 1")
    suspend fun getCoverById(id: String): CoverEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCovers(covers: List<CoverEntity>)

    // Exercises
    @Query("SELECT * FROM exercises")
    suspend fun getAllExercises(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE id IN (:ids)")
    suspend fun getExercisesByIds(ids: List<String>): List<ExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<ExerciseEntity>)

    // Routines & Blocks
    @Query("SELECT * FROM routines ORDER BY rotationOrder ASC")
    fun observeRoutinesOrdered(): Flow<List<RoutineEntity>>

    @Query("SELECT COUNT(*) FROM routines")
    suspend fun getRoutineCount(): Int

    @Query("SELECT * FROM routines WHERE id = :id LIMIT 1")
    suspend fun getRoutineById(id: String): RoutineEntity?

    @Query("SELECT * FROM routines WHERE isBase = 1 ORDER BY rotationOrder ASC")
    suspend fun getBaseRoutinesOrdered(): List<RoutineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutines(routines: List<RoutineEntity>)

    @Query("UPDATE routines SET isActive = 0")
    suspend fun clearAllActiveRoutines()

    @Query("UPDATE routines SET isActive = 1 WHERE id = :routineId")
    suspend fun markRoutineActive(routineId: String)

    @Transaction
    suspend fun setActiveRoutine(routineId: String) {
        clearAllActiveRoutines()
        markRoutineActive(routineId)
    }

    @Query("SELECT * FROM routine_blocks")
    fun observeAllBlocks(): Flow<List<RoutineBlockEntity>>

    @Query("SELECT * FROM routine_blocks WHERE routineId = :routineId ORDER BY dayIndex ASC")
    suspend fun getBlocksForRoutine(routineId: String): List<RoutineBlockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineBlocks(blocks: List<RoutineBlockEntity>)

    @Query("SELECT * FROM routine_exercises ORDER BY orderIndex ASC")
    fun observeAllRoutineExercises(): Flow<List<RoutineExerciseEntity>>

    @Query("SELECT * FROM routine_exercises WHERE blockId = :blockId ORDER BY orderIndex ASC")
    suspend fun getRoutineExercisesForBlock(blockId: String): List<RoutineExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineExercises(exercises: List<RoutineExerciseEntity>)

    // Sessions & Set Logs
    @Query("SELECT COUNT(*) FROM workout_sessions")
    suspend fun getSessionCount(): Int

    @Insert
    suspend fun insertWorkoutSession(session: WorkoutSessionEntity): Long

    @Insert
    suspend fun insertSetLogs(logs: List<SetLogEntity>)

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getWorkoutSessionById(sessionId: Long): WorkoutSessionEntity?

    @Query(
        """
        SELECT * FROM set_logs
        WHERE exerciseId = :exerciseId
          AND isCompleted = 1
          AND sessionId = (
              SELECT MAX(sessionId) FROM set_logs
              WHERE exerciseId = :exerciseId AND isCompleted = 1
          )
        ORDER BY setNumber ASC
        """
    )
    suspend fun getLastCompletedSetLogsForExercise(exerciseId: String): List<SetLogEntity>
}
