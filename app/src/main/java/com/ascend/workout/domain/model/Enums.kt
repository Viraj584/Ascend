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
                "UPPER_BACK" in normalized || "LOWER_BACK" in normalized || "BACK" in normalized ||
                    "LAT" in normalized || "TRAP" in normalized || "RHOMBOID" in normalized ||
                    "ROW" in normalized -> BACK
                "SHOULDER" in normalized || "DELT" in normalized || "OHP" in normalized -> SHOULDERS
                "QUAD" in normalized || "LEG" in normalized -> QUADS
                "HAM" in normalized || "POSTERIOR" in normalized -> HAMSTRINGS
                "GLUTE" in normalized || "HIP" in normalized -> GLUTES
                "BICEP" in normalized || "ARM" == normalized -> BICEPS
                "TRICEP" in normalized -> TRICEPS
                "ABS" in normalized || "ABDOMINAL" in normalized || "OBLIQUE" in normalized ||
                    "CORE" in normalized -> CORE
                "CALF" in normalized || "CALVES" in normalized -> CALVES
                "CARDIO" in normalized || "RUN" in normalized || "HIIT" in normalized ||
                    "CONDITIONING" in normalized -> CARDIO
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
                "EZ_BAR" in normalized || "CURL_BAR" in normalized || "TRAP_BAR" in normalized ||
                    "HEX_BAR" in normalized || "BAR" in normalized || "OLYMPIC" in normalized -> BARBELL
                "DUMB" in normalized || "DB" == normalized -> DUMBBELL
                "CABLE" in normalized || "PULLEY" in normalized -> CABLE
                "MACH" in normalized || "SMITH" in normalized || "PLATE_LOADED" in normalized ||
                    "HACK" in normalized || "LEG_PRESS" in normalized -> MACHINE
                "BODY" in normalized || "BW" == normalized || "CALISTHENICS" in normalized ||
                    "PULLUP_BAR" in normalized || "DIP" in normalized -> BODYWEIGHT
                "KETTLE" in normalized || "KB" == normalized -> KETTLEBELL
                "BAND" in normalized || "TUBE" in normalized -> BAND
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
    DROP_SET("D", "Drop Set"),
    FAILURE("F", "Failure");

    companion object {
        fun fromRaw(raw: String?): SetType = when (raw?.trim()?.uppercase()) {
            "DROP", "DROP_SET" -> DROP_SET
            "WARMUP", "WARM_UP" -> WARMUP
            "FAILURE" -> FAILURE
            else -> WORKING
        }
    }
}

enum class TimerMode(val displayName: String) {
    REST("Rest"),
    EMOM("EMOM"),
    CIRCUIT("Circuit")
}

enum class ExerciseTrackingType(val displayName: String) {
    WEIGHT_REPS("Weight & Reps"),
    TIMED("Timed / Isometric"),
    CARDIO("Cardio / Distance");

    companion object {
        fun fromRaw(raw: String?): ExerciseTrackingType = when (raw?.trim()?.uppercase()) {
            "TIMED", "ISOMETRIC", "TIME" -> TIMED
            "CARDIO", "DISTANCE" -> CARDIO
            else -> WEIGHT_REPS
        }
    }
}
