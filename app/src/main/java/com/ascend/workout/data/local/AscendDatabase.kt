package com.ascend.workout.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ascend.workout.data.local.dao.BodyMetricDao
import com.ascend.workout.data.local.dao.ExerciseDao
import com.ascend.workout.data.local.dao.RoutineDao
import com.ascend.workout.data.local.dao.WaterIntakeDao
import com.ascend.workout.data.local.dao.WorkoutDao
import com.ascend.workout.data.local.entity.BodyMetricEntity
import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.data.local.entity.RoutineExerciseEntity
import com.ascend.workout.data.local.entity.RoutineTemplateEntity
import com.ascend.workout.data.local.entity.WaterIntakeEntity
import com.ascend.workout.data.local.entity.WorkoutSessionEntity
import com.ascend.workout.data.local.entity.WorkoutSetEntity

@Database(
    entities = [
        ExerciseEntity::class,
        RoutineTemplateEntity::class,
        RoutineExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        BodyMetricEntity::class,
        WaterIntakeEntity::class
    ],
    version = 4,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AscendDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun bodyMetricDao(): BodyMetricDao
    abstract fun waterIntakeDao(): WaterIntakeDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE routine_exercises ADD COLUMN supersetGroup INTEGER")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN setType TEXT NOT NULL DEFAULT 'WORKING'")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN supersetGroup INTEGER")
                db.execSQL("UPDATE workout_sets SET setType = 'WARMUP' WHERE isWarmup = 1")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN cueNotes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exercises ADD COLUMN trackingType TEXT NOT NULL DEFAULT 'WEIGHT_REPS'")
                db.execSQL("UPDATE exercises SET trackingType = 'CARDIO' WHERE muscleGroup = 'CARDIO'")
                db.execSQL(
                    "UPDATE exercises SET trackingType = 'TIMED' WHERE LOWER(name) IN ('plank', 'side plank', 'dead hang', 'wall sit')"
                )
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN durationSeconds INTEGER")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN distanceMeters REAL")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN isRepPr INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN isVolumePr INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `water_intake_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `recordedAt` INTEGER NOT NULL, `amountMl` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_water_intake_logs_recordedAt` ON `water_intake_logs` (`recordedAt`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: AscendDatabase? = null

        fun getInstance(context: Context): AscendDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AscendDatabase::class.java,
                    "ascend_workout.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
