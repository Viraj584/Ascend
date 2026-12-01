package com.ascend.workout.domain.export

import com.ascend.workout.data.local.entity.BodyMetricEntity
import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.data.local.entity.RoutineWithExercises
import com.ascend.workout.data.local.entity.WorkoutSessionWithSets
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AscendBackupSnapshot(
    val exportedAtMillis: Long,
    val appVersion: String,
    val exercises: List<ExportExercise>,
    val routines: List<ExportRoutine>,
    val workoutSessions: List<ExportSession>,
    val bodyMetrics: List<ExportBodyMetric>
)

@Serializable
data class ExportExercise(
    val id: Long,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val isCustom: Boolean
)

@Serializable
data class ExportRoutine(
    val name: String,
    val splitTag: String,
    val description: String,
    val source: String,
    val exercises: List<ExportRoutineExercise>
)

@Serializable
data class ExportRoutineExercise(
    val exerciseName: String,
    val targetSets: Int,
    val targetRepMin: Int,
    val targetRepMax: Int,
    val restSeconds: Int,
    val supersetGroup: Int? = null
)

@Serializable
data class ExportSession(
    val name: String,
    val startedAt: Long,
    val finishedAt: Long?,
    val totalVolumeKg: Double,
    val notes: String,
    val sets: List<ExportSet>
)

@Serializable
data class ExportSet(
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val rpe: Float?,
    val isWarmup: Boolean,
    val isCompleted: Boolean,
    val isPr: Boolean,
    val setType: String = "WORKING",
    val supersetGroup: Int? = null
)

@Serializable
data class ExportBodyMetric(
    val recordedAt: Long,
    val weightKg: Double?,
    val bodyFatPercent: Float?,
    val waistCm: Double?,
    val chestCm: Double?,
    val armCm: Double?,
    val thighCm: Double?,
    val notes: String
)

object DataExportCodec {
    private val json = Json { prettyPrint = true }

    fun encodeSnapshot(
        appVersion: String,
        exercises: List<ExerciseEntity>,
        routines: List<RoutineWithExercises>,
        sessions: List<WorkoutSessionWithSets>,
        bodyMetrics: List<BodyMetricEntity>
    ): String {
        val snapshot = AscendBackupSnapshot(
            exportedAtMillis = System.currentTimeMillis(),
            appVersion = appVersion,
            exercises = exercises.map {
                ExportExercise(
                    id = it.id,
                    name = it.name,
                    muscleGroup = it.muscleGroup.name,
                    equipment = it.equipment.name,
                    isCustom = it.isCustom
                )
            },
            routines = routines.map { rw ->
                ExportRoutine(
                    name = rw.routine.name,
                    splitTag = rw.routine.splitTag,
                    description = rw.routine.description,
                    source = rw.routine.source.name,
                    exercises = rw.exercises.sortedBy { it.routineExercise.orderIndex }.map {
                        ExportRoutineExercise(
                            exerciseName = it.exercise.name,
                            targetSets = it.routineExercise.targetSets,
                            targetRepMin = it.routineExercise.targetRepMin,
                            targetRepMax = it.routineExercise.targetRepMax,
                            restSeconds = it.routineExercise.restSeconds,
                            supersetGroup = it.routineExercise.supersetGroup
                        )
                    }
                )
            },
            workoutSessions = sessions.map { sw ->
                ExportSession(
                    name = sw.session.name,
                    startedAt = sw.session.startedAt,
                    finishedAt = sw.session.finishedAt,
                    totalVolumeKg = sw.session.totalVolumeKg,
                    notes = sw.session.notes,
                    sets = sw.sets
                        .sortedWith(compareBy({ it.set.exerciseOrder }, { it.set.setNumber }))
                        .map {
                            ExportSet(
                                exerciseName = it.exercise.name,
                                setNumber = it.set.setNumber,
                                weightKg = it.set.weightKg,
                                reps = it.set.reps,
                                rpe = it.set.rpe,
                                isWarmup = it.set.isWarmup,
                                isCompleted = it.set.isCompleted,
                                isPr = it.set.isPr,
                                setType = it.set.setType.name,
                                supersetGroup = it.set.supersetGroup
                            )
                        }
                )
            },
            bodyMetrics = bodyMetrics.map {
                ExportBodyMetric(
                    recordedAt = it.recordedAt,
                    weightKg = it.weightKg,
                    bodyFatPercent = it.bodyFatPercent,
                    waistCm = it.waistCm,
                    chestCm = it.chestCm,
                    armCm = it.armCm,
                    thighCm = it.thighCm,
                    notes = it.notes
                )
            }
        )
        return json.encodeToString(snapshot)
    }
}
