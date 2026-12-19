package com.beastmode.gym.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.beastmode.gym.data.local.dao.BeastModeDao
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

@Database(
    entities = [
        UserProfileEntity::class,
        GymEntity::class,
        EquipmentEntity::class,
        CoverEntity::class,
        ExerciseEntity::class,
        RoutineEntity::class,
        RoutineBlockEntity::class,
        RoutineExerciseEntity::class,
        WorkoutSessionEntity::class,
        SetLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class BeastModeDatabase : RoomDatabase() {
    abstract fun beastModeDao(): BeastModeDao

    companion object {
        @Volatile
        private var INSTANCE: BeastModeDatabase? = null

        fun getInstance(context: Context): BeastModeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BeastModeDatabase::class.java,
                    "beast_mode_gym.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
