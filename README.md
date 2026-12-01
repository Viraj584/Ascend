# Ascend — Offline-First Android Gym Workout Tracker

**Ascend** (`com.ascend.workout`) is a 100% offline-first Native Android gym workout tracker built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, and **Kotlinx Serialization**. Designed around a minimal, warm-charcoal Material You dark UI, it pairs zero-friction set logging with an **AI Prompt → JSON Routine Importer** so you can generate custom splits with any external LLM without accounts, subscriptions, or network permissions.

Ascend 1.2.0 adds JSON backup import/restore, a background rest timer service, bodyweight-aware PR tracking, Keystore-backed App Lock secrets, and rolling hard-set analytics. Install the signed APK on Android 9 or newer to update an existing release installation. [Download Ascend 1.2.0](https://github.com/rushabhp-droid/Ascend/releases/download/v1.2.0/Ascend-1.2.0.apk) · [Changelog](CHANGELOG.md)

---

## Screenshots

Captured on an Android 17 emulator using the starter routines. Tap an image to view it at full resolution.

| Workout | Live workout | Progress |
| :---: | :---: | :---: |
| [![Workout home with options to start an empty session or a Push/Pull/Legs routine](docs/screenshots/workout.webp)](docs/screenshots/workout.webp) | [![Push Day workout with one completed bench press set and an active rest timer](docs/screenshots/logger.webp)](docs/screenshots/logger.webp) | [![Progress after one workout with 200 kg of volume and one weekly chest set](docs/screenshots/progress.webp)](docs/screenshots/progress.webp) |

| Routine templates | AI Routine Builder | Exercise library |
| :---: | :---: | :---: |
| [![Push and Pull templates with exercises, set counts, and rep targets](docs/screenshots/routines.webp)](docs/screenshots/routines.webp) | [![Split configuration with goal, experience, training days, session duration, and equipment](docs/screenshots/ai-builder.webp)](docs/screenshots/ai-builder.webp) | [![Searchable exercise list with muscle group and equipment filters](docs/screenshots/exercises.webp)](docs/screenshots/exercises.webp) |

## Key Features

### 1. Physique & Training Setup
- First-launch onboarding screen (skippable, and editable anytime from **Settings** or **Progress**).
- Captures current weight (`kg` / `lbs`), height (`cm` / `ft` + `in`), age, biological sex, primary goal, training experience, weekly frequency (`2–6 days`), available equipment, and injuries/focus notes.
- Automatically seeds your **Body Log** starting baseline, pre-fills the **AI Routine Builder**, and computes **Starting vs. Current Weight**, **BMI**, and **Estimated BMR** (Mifflin-St Jeor) in the Progress tab.

### 2. Live Workout Logger & Rest Timer
- Start an empty session or launch directly from any routine template.
- Log working sets and warm-up sets (`W` toggle) with weight, reps, and optional RPE, alongside previous-session hints (`Last: 80 kg × 8`).
- Automatic **Personal Record (PR)** detection using the Epley 1RM formula.
- Elapsed-realtime rest countdown timer (`SystemClock.elapsedRealtime()`) backed by an Android `ForegroundService` (`RestTimerService`) and `AlarmManager` completion trigger with lock-screen `-15s` / `+15s` / `Skip` actions, vibration, tone alert, and Android notifications.
- **Resume Active Workout** recovery banner on cold launch with automatic pending-edit flush on backgrounding, plus **1-tap Warm-Ups** and failure (`F`) set badges.

### 3. Routine Templates & AI Routine Builder
- Pre-seeded with 31 movements and a 3-day Push / Pull / Legs split.
- Full create, edit, reorder, duplicate, and delete support.
- **Copy Prompt → Paste JSON Workflow**:
  - Builds a tailored prompt embedding your physique profile, equipment, constraints, Ascend's local exercise catalog, optional **4-week training history** summary, and strict JSON schema.
  - Paste the JSON reply from ChatGPT, Claude, Gemini, or any local model; Ascend strips markdown fences, matches existing exercises with plural/alias normalization, flags custom movements and invalid bounds, lets you edit before saving, and imports atomically into Room.

### 4. Exercise Library, Analytics & Body Log
- Searchable exercise catalog filterable by muscle group and equipment, with custom exercise creation, form cues, and per-exercise **RPE-adjusted** & **bodyweight-aware** estimated 1RM progression charts (with automatic historical PR recalculation on edit/delete).
- Lifetime workout KPIs, weekly volume trend chart, **Weekly Hard Sets (Last 7 Days)** per muscle group, inspectable session history, and a bodyweight/body-fat/circumference log.
- System, Light, and Dark themes with manual override and Android 12+ Dynamic Color tracking live wallpaper changes.

### Phase 2 workout tools

- **Progressive Overload Advisor.** During a workout, Ascend uses prior completed sets, the target rep range and recorded RPE to suggest adding reps, increasing load or repeating a weight. Warm-ups are excluded. Bodyweight movements progress by reps.
- **Plate Calculator & Warm-up Generator.** Choose a target and bar in kg or lb to see plates per side and the achievable load. Preview a ramp to the working weight and insert it into the exercise. Regenerating replaces pending warm-ups and keeps completed ones.
- **Supersets and drop sets.** Assign exercises the same numbered group in a template or live workout. Add a drop set with an editable starting load of 80% of the preceding positive load, rounded to the nearest 0.5 kg.
- **EMOM and circuit timers.** Set work duration and round count. EMOM repeats the work interval with no separate rest phase. Circuit mode supports a rest interval.

### Health Connect and workout shortcuts

- In Settings, grant Health Connect access to exercise sessions and body weight. Manual sync sends up to 40 completed sessions and 50 weight entries through on-device IPC. It reads external weights from the past 30 days and counts external sessions from the past 14 days. Watch data comes through apps that write to Health Connect. Optional auto-sync exports newly finished workouts and newly logged weights.
- With App Lock off, the **home screen widget** and **Quick Settings tile** open your active workout or start the first routine in day order. If you have neither, they open Workout. The widget shows your session name and set progress. Ascend requests a widget refresh when you mark or unmark a set, add or delete a set, or insert warm-up sets.
- With App Lock on, both shortcuts show a generic prompt to open Ascend and hide workout and routine details. Changing App Lock requests an update for both. If Ascend is locked when you tap a shortcut, the command waits until you unlock the app.

### App Lock & Backups

- With App Lock enabled, unlock with your backup PIN or fingerprint. Credentials and retry deadlines are encrypted with Android Keystore (`AES-256-GCM`) and excluded from Android backups. Five incorrect PIN submissions trigger a 30-second cooldown, and `FLAG_SECURE` prevents app-switcher screenshots while locked.
- **Export & Restore JSON Backups:** Export a versioned JSON snapshot through the share sheet, or pick a backup file in Settings via Android's document picker to preview counts and **Merge** or **Replace All** atomically inside Room.
- Android cloud backup and device-to-device transfer exclude the workout database, app preferences, and encrypted lock secrets.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.2.10` (AGP built-in Kotlin) |
| **UI** | Jetpack Compose (Compose BOM `2025.05.00`), Material 3, Navigation Compose `2.8.4` |
| **Database** | Room `2.8.5` (KSP `2.3.14`, exported schemas in `app/schemas/`) |
| **Health Connect** | `androidx.health.connect:connect-client:1.1.0` |
| **Home screen widget** | `androidx.glance:glance-appwidget:1.1.1` and `androidx.glance:glance-material3:1.1.1` |
| **Serialization** | `kotlinx-serialization-json` `1.8.1` |
| **Build System** | AGP `9.5.3`, Gradle `9.9.0`, Java `17` bytecode (`minSdk = 28`, `compileSdk = 37`, `targetSdk = 35`) |

---

## Architecture & Project Structure

Ascend follows a clean single-activity offline-first architecture with manual DI (`AppContainer`) and canonical metric storage (`kg` and `cm`) converted to/from `kg/lbs` and `cm/ft-in` at the ViewModel/UI boundary:

```text
app/src/main/java/com/ascend/workout/
├── AscendApplication.kt             # Initializes AppContainer & seeds starter catalog
├── MainActivity.kt                  # Edge-to-edge NavHost, onboarding, bottom bar & settings
├── di/AppContainer.kt               # Manual DI container (DB, Preferences, Repo, Timer)
├── data/
│   ├── local/
│   │   ├── AscendDatabase.kt        # Room DB (6 entities, schema export enabled)
│   │   ├── Converters.kt            # Enum type converters
│   │   ├── SeedData.kt              # 31 starter exercises + 3 PPL templates
│   │   ├── dao/Daos.kt              # ExerciseDao, RoutineDao, WorkoutDao, BodyMetricDao
│   │   └── entity/Entities.kt       # Room entities & @Relation wrappers
│   ├── preferences/UserPreferences.kt # SharedPreferences + StateFlows (settings & profile)
│   └── repository/AscendRepository.kt # Transactional DB operations & PR detection
├── domain/
│   ├── ai/AiRoutineCodec.kt         # Prompt builder & resilient AI JSON importer
│   ├── export/DataExportCodec.kt    # Full JSON snapshot serializer
│   ├── model/Enums.kt               # MuscleGroup, Equipment, WeightUnit, BiologicalSex
│   └── util/WorkoutMath.kt          # Metric/Imperial conversions, Epley 1RM, BMI, BMR
├── timer/WorkoutTimerManager.kt     # Elapsed-realtime countdown, beep, vibration, alerts
└── ui/
    ├── theme/Theme.kt               # Minimal Material 3 dark palette + Dynamic Color
    ├── components/CommonComponents.kt # AscendCard, PillBadge, StatTile, TrendLineChart
    ├── viewmodel/                   # WorkoutViewModel, RoutinesViewModel, ProgressAndLibraryViewModel
    └── screens/                     # PhysiqueSetup, Workout, Routines, AiRoutine, Exercises, Progress, Settings
```

Phase 2 lives in the existing `app` module. The workout sheets in `ui/components/WorkoutToolsSheets.kt` use `domain/util/PlateCalculator.kt`, `domain/util/WarmupGenerator.kt`, and the interval modes in `timer/WorkoutTimerManager.kt`. Progression logic lives in `domain/overload/OverloadAdvisor.kt`. Android integration entry points are `health/HealthConnectSyncManager.kt`, `widget/AscendWorkoutWidget.kt`, and `tile/AscendQuickTileService.kt`.

### Room Database Schema

Room schema v2 retains all six tables. The registered `MIGRATION_1_2` adds nullable `supersetGroup` to routine exercises and workout sets. It adds `setType` to workout sets with default `WORKING` and marks existing warm-ups as `WARMUP`. Both exported schemas live under `app/schemas/`. AI routine JSON stays at version 1 and accepts an optional exercise-level `supersetGroup` from 1 through 6.

- `exercises` — Built-in & custom movements (`muscleGroup`, `equipment`, `instructions`, `defaultRestSeconds`)
- `routine_templates` & `routine_exercises` — Ordered routine templates with target sets, rep ranges, and rest durations
- `workout_sessions` & `workout_sets` — Active/completed sessions and individual sets (canonical `weightKg`, `reps`, `rpe`, `isWarmup`, `isCompleted`, `isPr`)
- `body_metrics` — Timestamped bodyweight, body fat %, and circumference entries (`waistCm`, `chestCm`, `armCm`, `thighCm`)

---

## AI Routine JSON Schema

When importing a plan via **AI Routine Builder**, external LLMs are prompted to return `schemaVersion: 1` JSON (single routine objects, JSON arrays, and markdown code fences are also accepted):

```json
{
  "schemaVersion": 1,
  "routines": [
    {
      "name": "Day 1 - Upper Body",
      "splitTag": "Upper/Lower",
      "description": "Strength & hypertrophy upper focus",
      "exercises": [
        {
          "name": "Barbell Bench Press",
          "muscleGroup": "CHEST",
          "equipment": "BARBELL",
          "sets": 4,
          "repMin": 6,
          "repMax": 8,
          "restSeconds": 120,
          "notes": "Keep 2 reps in reserve"
        }
      ]
    }
  ]
}
```

---

## Design System

Visual tokens and component guidelines are documented in [DESIGN.md](DESIGN.md) and modeled in Stitch (Project ID `13503682878620758988`):
- Minimal dark Material 3 palette (`#141218` warm charcoal, `#1D1B20` / `#26232B` tonal containers, `#D0BCFF` soft lavender accent, `#4F378B` plum tonal containers)
- Optional **Dynamic Color** on Android 12+ (`API 31+`)
- Tabular figures (`tnum`) across all timers, weights, reps, and analytics

---

## Building & Running

### Android Studio
1. Open the repository root in **Android Studio** (`2026.2.2+` / AGP `9.5.3`, Gradle `9.9.0`, `compileSdk = 37`, `minSdk = 28`).
2. Select the `app` run configuration and deploy to a device or emulator.

### CLI Build Script
Use `./build-apk.sh` (auto-discovers JDK `17`–`25` and the Android SDK, uses local Gradle `9.9.0` if the wrapper archive isn't cached, runs unit tests, and outputs to `./dist/`):

```bash
./build-apk.sh                    # Runs testDebugUnitTest + assembleDebug -> dist/ascend-debug.apk
./build-apk.sh release            # Builds dist/ascend-release.apk for local installation
./build-apk.sh release --skip-tests
./build-apk.sh debug --install    # Builds debug APK and installs via adb
./build-apk.sh release --install  # Installs the minified release build via adb
```

The script signs local release APKs with this machine's debug key so they can update a debug installation signed on the same machine. GitHub release APKs use the project’s release signing key so Android can install updates over earlier published versions.

### Unit Tests
Unit tests live under `app/src/test/java/com/ascend/workout/` (`WorkoutMathTest`, `RoutineSorterTest`, `PinHasherTest`, `AiRoutineCodecTest`, `OverloadAdvisorTest`, `PlateCalculatorAndWarmupTest`, `DataExportCodecTest`, and `PrRecalculatorTest`), and instrumented Room migration tests live under `app/src/androidTest/java/com/ascend/workout/AscendMigrationTest.kt`:

```bash
./gradlew testDebugUnitTest lintDebug
```

---

## License

Licensed under the MIT License — see [LICENSE](LICENSE).
