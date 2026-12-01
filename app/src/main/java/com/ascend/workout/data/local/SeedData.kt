package com.ascend.workout.data.local

import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.ExerciseTrackingType
import com.ascend.workout.domain.model.MuscleGroup

object SeedData {
    val defaultExercises: List<ExerciseEntity> = listOf(
        // Chest
        ExerciseEntity(
            name = "Barbell Bench Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            instructions = "Retract shoulder blades, plant feet, lower bar to mid-chest under control, press up explosively.",
            defaultRestSeconds = 120
        ),
        ExerciseEntity(
            name = "Incline Dumbbell Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = Equipment.DUMBBELL,
            instructions = "Set bench to 30-45 degrees. Lower dumbbells to upper chest with elbows at ~45 degrees.",
            defaultRestSeconds = 90
        ),
        ExerciseEntity(
            name = "Cable Chest Fly",
            muscleGroup = MuscleGroup.CHEST,
            equipment = Equipment.CABLE,
            instructions = "Keep a slight bend in elbows, sweep arms together in front of chest, squeeze for 1 second.",
            defaultRestSeconds = 60
        ),
        ExerciseEntity(
            name = "Chest Dip",
            muscleGroup = MuscleGroup.CHEST,
            equipment = Equipment.BODYWEIGHT,
            instructions = "Lean torso slightly forward, lower until shoulders are just below elbows, drive back up.",
            defaultRestSeconds = 90
        ),
        // Back
        ExerciseEntity(
            name = "Barbell Bent-Over Row",
            muscleGroup = MuscleGroup.BACK,
            equipment = Equipment.BARBELL,
            instructions = "Hinge at hips with flat back, pull bar toward lower ribs, pause briefly at top.",
            defaultRestSeconds = 120
        ),
        ExerciseEntity(
            name = "Lat Pulldown",
            muscleGroup = MuscleGroup.BACK,
            equipment = Equipment.CABLE,
            instructions = "Grip slightly wider than shoulders, pull bar to upper chest by driving elbows down.",
            defaultRestSeconds = 90
        ),
        ExerciseEntity(
            name = "Seated Cable Row",
            muscleGroup = MuscleGroup.BACK,
            equipment = Equipment.CABLE,
            instructions = "Keep chest tall, pull handle to midsection, squeeze shoulder blades together.",
            defaultRestSeconds = 90
        ),
        ExerciseEntity(
            name = "Pull-Up",
            muscleGroup = MuscleGroup.BACK,
            equipment = Equipment.BODYWEIGHT,
            instructions = "Start from a dead hang, pull chest toward bar without swinging, lower under control.",
            defaultRestSeconds = 120
        ),
        ExerciseEntity(
            name = "Single-Arm Dumbbell Row",
            muscleGroup = MuscleGroup.BACK,
            equipment = Equipment.DUMBBELL,
            instructions = "Brace one hand on bench, row dumbbell toward hip keeping torso square.",
            defaultRestSeconds = 75
        ),
        // Shoulders
        ExerciseEntity(
            name = "Overhead Barbell Press",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = Equipment.BARBELL,
            instructions = "Brace core and glutes, press bar straight overhead until biceps align with ears.",
            defaultRestSeconds = 120
        ),
        ExerciseEntity(
            name = "Dumbbell Shoulder Press",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = Equipment.DUMBBELL,
            instructions = "Press dumbbells overhead from ear height without arching lower back.",
            defaultRestSeconds = 90
        ),
        ExerciseEntity(
            name = "Dumbbell Lateral Raise",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = Equipment.DUMBBELL,
            instructions = "Raise dumbbells out to shoulder height with soft elbows; control the eccentric.",
            defaultRestSeconds = 60
        ),
        ExerciseEntity(
            name = "Face Pull",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = Equipment.CABLE,
            instructions = "Pull rope toward forehead while externally rotating hands; focus on rear delts.",
            defaultRestSeconds = 60
        ),
        // Quads & Legs
        ExerciseEntity(
            name = "Barbell Back Squat",
            muscleGroup = MuscleGroup.QUADS,
            equipment = Equipment.BARBELL,
            instructions = "Brace core, sit hips back and down until thighs are at least parallel, drive through mid-foot.",
            defaultRestSeconds = 150
        ),
        ExerciseEntity(
            name = "Leg Press",
            muscleGroup = MuscleGroup.QUADS,
            equipment = Equipment.MACHINE,
            instructions = "Place feet shoulder-width on sled, lower knees toward chest without lifting lower back.",
            defaultRestSeconds = 120
        ),
        ExerciseEntity(
            name = "Bulgarian Split Squat",
            muscleGroup = MuscleGroup.QUADS,
            equipment = Equipment.DUMBBELL,
            instructions = "Rear foot elevated on bench, lower back knee toward floor keeping front knee tracked.",
            defaultRestSeconds = 90
        ),
        ExerciseEntity(
            name = "Leg Extension",
            muscleGroup = MuscleGroup.QUADS,
            equipment = Equipment.MACHINE,
            instructions = "Extend knees smoothly to full lockout, pause briefly, lower slowly.",
            defaultRestSeconds = 60
        ),
        // Hamstrings & Glutes
        ExerciseEntity(
            name = "Romanian Deadlift",
            muscleGroup = MuscleGroup.HAMSTRINGS,
            equipment = Equipment.BARBELL,
            instructions = "Soft knees, hinge hips back keeping bar close to legs until deep hamstring stretch.",
            defaultRestSeconds = 120
        ),
        ExerciseEntity(
            name = "Conventional Deadlift",
            muscleGroup = MuscleGroup.HAMSTRINGS,
            equipment = Equipment.BARBELL,
            instructions = "Set lats tight, push floor away with legs, lock out hips and knees together.",
            defaultRestSeconds = 180
        ),
        ExerciseEntity(
            name = "Lying Leg Curl",
            muscleGroup = MuscleGroup.HAMSTRINGS,
            equipment = Equipment.MACHINE,
            instructions = "Keep hips pressed into pad, curl pad toward glutes, lower for 2-3 seconds.",
            defaultRestSeconds = 60
        ),
        ExerciseEntity(
            name = "Barbell Hip Thrust",
            muscleGroup = MuscleGroup.GLUTES,
            equipment = Equipment.BARBELL,
            instructions = "Upper back on bench, drive heels to full hip extension, squeeze glutes at top.",
            defaultRestSeconds = 90
        ),
        // Calves
        ExerciseEntity(
            name = "Standing Calf Raise",
            muscleGroup = MuscleGroup.CALVES,
            equipment = Equipment.MACHINE,
            instructions = "Pause 1 second at bottom stretch, press all the way onto toes, pause at top.",
            defaultRestSeconds = 60
        ),
        // Biceps
        ExerciseEntity(
            name = "Barbell Bicep Curl",
            muscleGroup = MuscleGroup.BICEPS,
            equipment = Equipment.BARBELL,
            instructions = "Keep elbows pinned to sides, curl bar up without swinging torso.",
            defaultRestSeconds = 60
        ),
        ExerciseEntity(
            name = "Incline Dumbbell Curl",
            muscleGroup = MuscleGroup.BICEPS,
            equipment = Equipment.DUMBBELL,
            instructions = "Sit on 45-degree incline bench, let arms hang behind torso for deep bicep stretch.",
            defaultRestSeconds = 60
        ),
        ExerciseEntity(
            name = "Hammer Curl",
            muscleGroup = MuscleGroup.BICEPS,
            equipment = Equipment.DUMBBELL,
            instructions = "Neutral grip palms facing inward, curl smoothly keeping wrists straight.",
            defaultRestSeconds = 60
        ),
        // Triceps
        ExerciseEntity(
            name = "Cable Tricep Pushdown",
            muscleGroup = MuscleGroup.TRICEPS,
            equipment = Equipment.CABLE,
            instructions = "Pin elbows at sides, extend forearms down fully, control return.",
            defaultRestSeconds = 60
        ),
        ExerciseEntity(
            name = "Overhead Cable Tricep Extension",
            muscleGroup = MuscleGroup.TRICEPS,
            equipment = Equipment.CABLE,
            instructions = "Lean slightly forward, extend elbows overhead for full long-head stretch.",
            defaultRestSeconds = 60
        ),
        ExerciseEntity(
            name = "EZ-Bar Skull Crusher",
            muscleGroup = MuscleGroup.TRICEPS,
            equipment = Equipment.BARBELL,
            instructions = "Keep upper arms angled slightly back, lower bar behind forehead, extend smoothly.",
            defaultRestSeconds = 75
        ),
        // Core
        ExerciseEntity(
            name = "Hanging Leg Raise",
            muscleGroup = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            instructions = "Curl pelvis upward as you raise legs to parallel or higher; avoid swinging.",
            defaultRestSeconds = 60
        ),
        ExerciseEntity(
            name = "Cable Crunch",
            muscleGroup = MuscleGroup.CORE,
            equipment = Equipment.CABLE,
            instructions = "Kneel below rope, flex spine ribs-to-pelvis rather than hinging at the hips.",
            defaultRestSeconds = 60
        ),
        ExerciseEntity(
            name = "Plank",
            muscleGroup = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            instructions = "Brace abs and glutes in a straight line from shoulders to heels.",
            defaultRestSeconds = 60,
            trackingType = ExerciseTrackingType.TIMED
        )
    )

    data class PresetExerciseSpec(
        val exerciseName: String,
        val sets: Int,
        val repMin: Int,
        val repMax: Int,
        val restSeconds: Int
    )

    data class PresetRoutineSpec(
        val name: String,
        val splitTag: String,
        val description: String,
        val exercises: List<PresetExerciseSpec>
    )

    val defaultRoutines: List<PresetRoutineSpec> = listOf(
        PresetRoutineSpec(
            name = "Push Day (Strength & Hypertrophy)",
            splitTag = "PPL",
            description = "Chest, front/side delts, and triceps compound + isolation work.",
            exercises = listOf(
                PresetExerciseSpec("Barbell Bench Press", 4, 5, 8, 120),
                PresetExerciseSpec("Incline Dumbbell Press", 3, 8, 12, 90),
                PresetExerciseSpec("Overhead Barbell Press", 3, 6, 10, 120),
                PresetExerciseSpec("Dumbbell Lateral Raise", 4, 12, 15, 60),
                PresetExerciseSpec("Cable Tricep Pushdown", 3, 10, 15, 60)
            )
        ),
        PresetRoutineSpec(
            name = "Pull Day (Back & Biceps)",
            splitTag = "PPL",
            description = "Vertical and horizontal pulls paired with rear delts and biceps.",
            exercises = listOf(
                PresetExerciseSpec("Barbell Bent-Over Row", 4, 6, 10, 120),
                PresetExerciseSpec("Lat Pulldown", 3, 8, 12, 90),
                PresetExerciseSpec("Seated Cable Row", 3, 10, 12, 90),
                PresetExerciseSpec("Face Pull", 3, 12, 15, 60),
                PresetExerciseSpec("Incline Dumbbell Curl", 3, 10, 12, 60)
            )
        ),
        PresetRoutineSpec(
            name = "Leg Day (Squat & Hinge)",
            splitTag = "PPL",
            description = "Quads, hamstrings, calves, and core foundation.",
            exercises = listOf(
                PresetExerciseSpec("Barbell Back Squat", 4, 5, 8, 150),
                PresetExerciseSpec("Romanian Deadlift", 3, 8, 10, 120),
                PresetExerciseSpec("Leg Press", 3, 10, 12, 120),
                PresetExerciseSpec("Lying Leg Curl", 3, 10, 15, 60),
                PresetExerciseSpec("Standing Calf Raise", 4, 12, 15, 60),
                PresetExerciseSpec("Hanging Leg Raise", 3, 10, 15, 60)
            )
        )
    )
}
