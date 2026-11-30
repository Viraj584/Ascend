package com.ascend.workout.data.local

import androidx.room.TypeConverter
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.MuscleGroup
import com.ascend.workout.domain.model.RoutineSource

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
}
