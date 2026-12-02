package com.ascend.workout.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.ExerciseTrackingType
import com.ascend.workout.domain.model.MuscleGroup
import com.ascend.workout.domain.model.RoutineSource
import com.ascend.workout.domain.model.SetType

@Entity(
    tableName = "exercises",
    indices = [Index(value = ["name"], unique = false)]
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: Equipment,
    val instructions: String = "",
    val isCustom: Boolean = false,
    val defaultRestSeconds: Int = 90,
    @ColumnInfo(defaultValue = "")
    val cueNotes: String = "",
    @ColumnInfo(defaultValue = "WEIGHT_REPS")
    val trackingType: ExerciseTrackingType = ExerciseTrackingType.WEIGHT_REPS
)

@Entity(tableName = "routine_templates")
data class RoutineTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val splitTag: String = "Custom",
    val source: RoutineSource = RoutineSource.MANUAL,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "routine_exercises",
    foreignKeys = [
        ForeignKey(
            entity = RoutineTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("routineId"), Index("exerciseId")]
)
data class RoutineExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val exerciseId: Long,
    val orderIndex: Int,
    val targetSets: Int = 3,
    val targetRepMin: Int = 8,
    val targetRepMax: Int = 12,
    val restSeconds: Int = 90,
    val notes: String = "",
    val supersetGroup: Int? = null
)

data class RoutineExerciseWithDetails(
    @Embedded val routineExercise: RoutineExerciseEntity,
    @Relation(
        parentColumn = "exerciseId",
        entityColumn = "id"
    )
    val exercise: ExerciseEntity
)

data class RoutineWithExercises(
    @Embedded val routine: RoutineTemplateEntity,
    @Relation(
        entity = RoutineExerciseEntity::class,
        parentColumn = "id",
        entityColumn = "routineId"
    )
    val exercises: List<RoutineExerciseWithDetails>
)

@Entity(
    tableName = "workout_sessions",
    indices = [Index("startedAt"), Index("finishedAt")]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long? = null,
    val name: String,
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null,
    val notes: String = "",
    val totalVolumeKg: Double = 0.0
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("exerciseId")]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseOrder: Int,
    val setNumber: Int,
    val weightKg: Double = 0.0,
    val reps: Int = 0,
    val rpe: Float? = null,
    val isWarmup: Boolean = false,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val isPr: Boolean = false,
    @ColumnInfo(defaultValue = "WORKING")
    val setType: SetType = SetType.WORKING,
    val supersetGroup: Int? = null,
    val durationSeconds: Int? = null,
    val distanceMeters: Double? = null,
    @ColumnInfo(defaultValue = "0")
    val isRepPr: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val isVolumePr: Boolean = false
) {
    val hasAnyPr: Boolean
        get() = isPr || isRepPr || isVolumePr
}

data class WorkoutSetWithExercise(
    @Embedded val set: WorkoutSetEntity,
    @Relation(
        parentColumn = "exerciseId",
        entityColumn = "id"
    )
    val exercise: ExerciseEntity
)

data class WorkoutSessionWithSets(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(
        entity = WorkoutSetEntity::class,
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val sets: List<WorkoutSetWithExercise>
)

@Entity(
    tableName = "body_metrics",
    indices = [Index("recordedAt")]
)
data class BodyMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordedAt: Long = System.currentTimeMillis(),
    val weightKg: Double? = null,
    val bodyFatPercent: Float? = null,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val armCm: Double? = null,
    val thighCm: Double? = null,
    val notes: String = ""
)

@Entity(
    tableName = "water_intake_logs",
    indices = [Index("recordedAt")]
)
data class WaterIntakeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordedAt: Long = System.currentTimeMillis(),
    val amountMl: Int
)
