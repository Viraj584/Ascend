package com.ascend.workout.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ascend.workout.data.local.dao.BodyMetricDao
import com.ascend.workout.data.local.dao.ExerciseDao
import com.ascend.workout.data.local.dao.RoutineDao
import com.ascend.workout.data.local.dao.WorkoutDao
import com.ascend.workout.data.local.entity.BodyMetricEntity
import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.data.local.entity.RoutineExerciseEntity
import com.ascend.workout.data.local.entity.RoutineTemplateEntity
import com.ascend.workout.data.local.entity.WorkoutSessionEntity
import com.ascend.workout.data.local.entity.WorkoutSetEntity

@Database(
    entities = [
        ExerciseEntity::class,
        RoutineTemplateEntity::class,
        RoutineExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        BodyMetricEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AscendDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun bodyMetricDao(): BodyMetricDao

    companion object {
        @Volatile
        private var INSTANCE: AscendDatabase? = null

        fun getInstance(context: Context): AscendDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AscendDatabase::class.java,
                    "ascend_workout.db"
                ).setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
