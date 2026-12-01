package com.ascend.workout

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ascend.workout.data.local.AscendDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class AscendMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AscendDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    @Throws(IOException::class)
    fun migrate1To2_backfillsSetTypeAndPreservesData() {
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL("INSERT INTO exercises (id, name, muscleGroup, equipment, instructions, isCustom, defaultRestSeconds) VALUES (1, 'Bench Press', 'CHEST', 'BARBELL', '', 0, 90)")
            execSQL("INSERT INTO routine_templates (id, name, description, splitTag, source, createdAt, updatedAt) VALUES (1, 'Push', '', 'PPL', 'PRESET', 1000, 1000)")
            execSQL("INSERT INTO routine_exercises (id, routineId, exerciseId, orderIndex, targetSets, targetRepMin, targetRepMax, restSeconds, notes) VALUES (1, 1, 1, 0, 3, 8, 12, 90, '')")
            execSQL("INSERT INTO workout_sessions (id, routineId, name, startedAt, finishedAt, notes, totalVolumeKg) VALUES (1, 1, 'Push', 1000, 2000, '', 500.0)")
            execSQL("INSERT INTO workout_sets (id, sessionId, exerciseId, exerciseOrder, setNumber, weightKg, reps, rpe, isWarmup, isCompleted, completedAt, isPr) VALUES (1, 1, 1, 0, 1, 40.0, 10, NULL, 1, 1, 1500, 0)")
            execSQL("INSERT INTO workout_sets (id, sessionId, exerciseId, exerciseOrder, setNumber, weightKg, reps, rpe, isWarmup, isCompleted, completedAt, isPr) VALUES (2, 1, 1, 0, 2, 80.0, 8, 8.0, 0, 1, 1800, 0)")
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            TEST_DB,
            2,
            true,
            AscendDatabase.MIGRATION_1_2
        )

        migratedDb.query("SELECT setNumber, setType, supersetGroup FROM workout_sets ORDER BY setNumber ASC").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("WARMUP", cursor.getString(1))
            assertTrue(cursor.isNull(2))
            assertTrue(cursor.moveToNext())
            assertEquals("WORKING", cursor.getString(1))
            assertTrue(cursor.isNull(2))
        }
        migratedDb.close()
    }

    companion object {
        private const val TEST_DB = "ascend_migration_test.db"
    }
}
