package com.ascend.workout.data.local

import androidx.room.TypeConverter
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.ExerciseTrackingType
import com.ascend.workout.domain.model.MuscleGroup
import com.ascend.workout.domain.model.RoutineSource
import com.ascend.workout.domain.model.SetType

class Converters {
    @TypeConverter
    fun fromMuscleGroup(value: MuscleGroup): String = value.name

    @TypeConverter
    fun toMuscleGroup(value: String): MuscleGroup = MuscleGroup.fromFlexible(value)

    @TypeConverter
    fun fromEquipment(value: Equipment): String = value.name

    @TypeConverter
    fun toEquipment(value: String): Equipment = Equipment.fromFlexible(value)

    @TypeConverter
    fun fromRoutineSource(value: RoutineSource): String = value.name

    @TypeConverter
    fun toRoutineSource(value: String): RoutineSource =
        RoutineSource.entries.firstOrNull { it.name == value } ?: RoutineSource.MANUAL

    @TypeConverter
    fun fromSetType(value: SetType): String = value.name

    @TypeConverter
    fun toSetType(value: String?): SetType = SetType.fromRaw(value)

    @TypeConverter
    fun fromTrackingType(value: ExerciseTrackingType): String = value.name

    @TypeConverter
    fun toTrackingType(value: String?): ExerciseTrackingType = ExerciseTrackingType.fromRaw(value)
}
