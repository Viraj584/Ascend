package com.ascend.workout.domain.model

enum class MuscleGroup(val displayName: String) {
    CHEST("Chest"),
    BACK("Back"),
    SHOULDERS("Shoulders"),
    QUADS("Quads"),
    HAMSTRINGS("Hamstrings"),
    GLUTES("Glutes"),
    BICEPS("Biceps"),
    TRICEPS("Triceps"),
    CORE("Core"),
    CALVES("Calves"),
    FULL_BODY("Full Body"),
    CARDIO("Cardio");

    companion object {
        fun fromFlexible(raw: String): MuscleGroup {
            val normalized = raw.trim().uppercase().replace(" ", "_").replace("-", "_")
            return entries.firstOrNull {
                it.name == normalized || it.displayName.uppercase().replace(" ", "_") == normalized
            } ?: when {
                "CHEST" in normalized || "PEC" in normalized -> CHEST
                "BACK" in normalized || "LAT" in normalized || "ROW" in normalized -> BACK
                "SHOULDER" in normalized || "DELT" in normalized -> SHOULDERS
                "QUAD" in normalized || "LEG" in normalized -> QUADS
                "HAM" in normalized -> HAMSTRINGS
                "GLUTE" in normalized || "HIP" in normalized -> GLUTES
                "BICEP" in normalized -> BICEPS
                "TRICEP" in normalized -> TRICEPS
                "ABS" in normalized || "CORE" in normalized -> CORE
                "CALF" in normalized || "CALVES" in normalized -> CALVES
                "CARDIO" in normalized || "RUN" in normalized -> CARDIO
                else -> FULL_BODY
            }
        }
    }
}

enum class Equipment(val displayName: String) {
    BARBELL("Barbell"),
    DUMBBELL("Dumbbell"),
    CABLE("Cable"),
    MACHINE("Machine"),
    BODYWEIGHT("Bodyweight"),
    KETTLEBELL("Kettlebell"),
    BAND("Band"),
    OTHER("Other");

    companion object {
        fun fromFlexible(raw: String): Equipment {
            val normalized = raw.trim().uppercase().replace(" ", "_").replace("-", "_")
            return entries.firstOrNull {
                it.name == normalized || it.displayName.uppercase() == normalized
            } ?: when {
                "BAR" in normalized -> BARBELL
                "DUMB" in normalized || "DB" == normalized -> DUMBBELL
                "CABLE" in normalized || "PULLEY" in normalized -> CABLE
                "MACH" in normalized || "SMITH" in normalized -> MACHINE
                "BODY" in normalized || "BW" == normalized -> BODYWEIGHT
                "KETTLE" in normalized || "KB" == normalized -> KETTLEBELL
                "BAND" in normalized -> BAND
                else -> OTHER
            }
        }
    }
}

enum class WeightUnit(val label: String, val lengthLabel: String) {
    KG("kg", "cm"),
    LBS("lbs", "in")
}

enum class RoutineSource {
    PRESET,
    MANUAL,
    AI_JSON
}

enum class BiologicalSex(val displayName: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other"),
    UNSPECIFIED("Prefer not to say")
}

enum class AppThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class SetType(val shortBadge: String, val displayName: String) {
    WORKING("", "Working"),
    WARMUP("W", "Warm-up"),
    DROP_SET("D", "Drop Set");

    companion object {
        fun fromRaw(raw: String?): SetType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: WORKING
    }
}

enum class TimerMode(val displayName: String) {
    REST("Rest"),
    EMOM("EMOM"),
    CIRCUIT("Circuit")
}
