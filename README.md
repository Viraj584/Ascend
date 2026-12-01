# Ascend — Offline-First Android Gym Workout Tracker

**Ascend** (`com.ascend.workout`) is a 100% offline-first Native Android gym workout tracker built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, and **Kotlinx Serialization**. Designed around a minimal, warm-charcoal Material You dark UI, it pairs zero-friction set logging with an **AI Prompt → JSON Routine Importer** so you can generate custom splits with any external LLM without accounts, subscriptions, or network permissions.

Ascend 1.3.0 adds in-session exercise swaps and reordering, timed holds, cardio distance and duration, and widget set completion. Progress now shows weekly consistency, muscle recovery estimates, and records for reps and volume. Install the signed APK on Android 9 or newer to update an existing release installation. [Download Ascend 1.3.0](https://github.com/rushabhp-droid/Ascend/releases/download/v1.3.0/Ascend-1.3.0.apk) · [Changelog](CHANGELOG.md)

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
- Log working sets and warm-up sets (`W` toggle) with weight, reps, and optional RPE, alongside tracking-type-aware previous-session hints (`Last: 80 kg × 8`, a prior hold duration, or a prior distance/time).
- **Exercise tracking types** adapt each set row: `WEIGHT_REPS` uses weight and reps, `TIMED` records hold seconds (with optional added load) and offers a one-tap hold timer, and `CARDIO` records distance in `km`/`mi` plus elapsed minutes. Distance is stored canonically in meters.
- Automatic multi-type **Personal Record (PR)** detection: bodyweight-aware Epley 1RM (`1RM`), most reps at a comparable load (`REP`), highest set volume (`VOL`), and peak duration/distance for timed and cardio movements. Historical flags are recalculated after set or session edits.
- In each exercise card’s action menu, **swap** to another exercise while keeping the exercise position, **move** the exercise up or down, add or edit persistent **cue notes**, open the plate calculator for weight-and-reps exercises, or remove the exercise. Swapping resets completion and PR flags and seeds the new movement from its own history.
- When finishing a session launched from a template, optionally **update the routine template with live exercise and set changes**. The sync rewrites exercise order, working-set counts, and superset groups while preserving existing target rep ranges, rest, and notes.
- Elapsed-realtime rest countdown timer (`SystemClock.elapsedRealtime()`) backed by an Android `ForegroundService` (`RestTimerService`) and `AlarmManager` completion trigger with lock-screen `-15s` / `+15s` / `Skip` actions, vibration, tone alert, and Android notifications.
- **Resume Active Workout** recovery banner on cold launch with automatic pending-edit flush on backgrounding, plus **1-tap Warm-Ups** and failure (`F`) set badges (`SetType.FAILURE`).

### 3. Routine Templates & AI Routine Builder
- Pre-seeded with 31 movements and a 3-day Push / Pull / Legs split.
- Full create, edit, reorder, duplicate, and delete support.
- **Copy Prompt → Paste JSON Workflow**:
  - Builds a tailored prompt embedding your physique profile, equipment, constraints, Ascend's local exercise catalog, optional **4-week training history** summary, and strict JSON schema.
  - Paste the JSON reply from ChatGPT, Claude, Gemini, or any local model; Ascend strips markdown fences, matches existing exercises with plural/alias normalization, flags custom movements and invalid bounds, lets you edit before saving, and imports atomically into Room. An optional exercise `trackingType` is accepted; matched exercises keep their saved type, while new movements fall back to `CARDIO` for cardio exercises, `TIMED` for plank/wall-sit/dead-hang names, or `WEIGHT_REPS` otherwise.

### 4. Exercise Library, Analytics & Body Log
- Searchable exercise catalog filterable by muscle group and equipment. Custom exercises can choose `WEIGHT_REPS`, `TIMED`, or `CARDIO` tracking and save **personal cue notes**; cue notes are editable from the library and directly during a workout, and appear on the exercise card. Weight-and-reps sets have **RPE-adjusted** and **bodyweight-aware** estimated 1RM progression charts with automatic historical PR recalculation on edit/delete.
- Lifetime workout KPIs, a **PR Breakdown** with `1RM/Peak`, `Rep PR`, and `Vol PR` badges, weekly volume trend, and **Weekly Hard Sets (Last 7 Days)** per muscle group.
- **Consistency & Streak:** a 12-week calendar heatmap shades each day by workout intensity, tracks active days, shows progress toward the weekly workout goal from your physique profile, and counts consecutive weeks that meet it.
- **Muscle Readiness & Mesocycle:** readiness percentages, recent hard sets, and hours since last trained are shown for recently trained muscle groups with `Ready` / `Recovering` / `Needs Rest` states. The mesocycle card tracks block week, 14-day average RPE, high-RPE sessions, deload suggestions, an active-deload toggle, and a **Start New Mesocycle Block** action. Deload mode lowers progressive-overload suggestions to about 75% load and 70% reps.
- Inspectable session history shows timed holds and cardio distance/time correctly, alongside a bodyweight/body-fat/circumference log.
- System, Light, and Dark themes with manual override and Android 12+ Dynamic Color tracking live wallpaper changes.

### Phase 2 workout tools

- **Progressive Overload Advisor.** For weight-and-reps movements, Ascend uses prior completed sets, the target rep range and recorded RPE to suggest adding reps, increasing load or repeating a weight. Warm-ups are excluded, bodyweight movements progress by reps, timed/cardio movements are skipped, and deload mode suggests roughly 75% load with about 70% reps.
- **Plate Calculator & Warm-up Generator.** Choose a target and bar in kg or lb to see plates per side and the achievable load. Preview a ramp to the working weight and insert it into the exercise. Regenerating replaces pending warm-ups and keeps completed ones.
- **Supersets and drop sets.** Assign exercises the same numbered group in a template or live workout. Add a drop set with an editable starting load of 80% of the preceding positive load, rounded to the nearest 0.5 kg.
- **EMOM and circuit timers.** Set work duration and round count. EMOM repeats the work interval with no separate rest phase. Circuit mode supports a rest interval.

### Health Connect and workout shortcuts

- In Settings, grant Health Connect access to exercise sessions and body weight. Manual sync sends up to 40 completed sessions and 50 weight entries through on-device IPC. It reads external weights from the past 30 days and counts external sessions from the past 14 days. Watch data comes through apps that write to Health Connect. Optional auto-sync exports newly finished workouts and newly logged weights.
- With App Lock off, the **home screen widget** and **Quick Settings tile** use the non-exported `WorkoutShortcut` activity alias: they open your active workout or start the first routine in day order, and open Workout if neither exists. The public launcher ignores shortcut extras. Widget and tile commands are not accepted from arbitrary external callers.
- The Glance widget collects Room changes for the active session and routines, so its session name, completed-set counter, next-set target, and shortcut update live. An active session with a pending set exposes **Log Set ✓**: it completes the next set, starts that exercise’s rest timer, and refreshes the widget and tile. The action re-checks App Lock before mutating workout state. Ascend also requests a widget refresh after set completion, add, delete, warm-up insertion, exercise swap, and routine changes.
- With App Lock on, both shortcuts show a generic prompt to open Ascend and hide workout and routine details; the widget switches off its Room collections. Changing App Lock requests updates for both. If Ascend is locked when you tap a shortcut, the command remains pending through recreation and runs only after unlock and onboarding are satisfied.

### App Lock & Backups

- With App Lock enabled, unlock with your backup PIN or fingerprint. Credentials and retry deadlines are encrypted with Android Keystore (`AES-256-GCM`) and excluded from Android backups. Five incorrect PIN submissions trigger a 30-second cooldown. `FLAG_SECURE` blocks app-switcher screenshots while App Lock is enabled or the app is locked, and the backup-PIN setup dialog uses `SecureFlagPolicy.SecureOn`.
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

Ascend follows a clean single-activity offline-first architecture with manual DI (`AppContainer`) and canonical metric storage (`kg`, `cm`, and distance in meters) converted to/from `kg`/`lbs`, `cm`/`ft-in`, and `km`/`mi` at the ViewModel/UI boundary:

```text
app/src/main/java/com/ascend/workout/
├── AscendApplication.kt             # Initializes AppContainer & seeds starter catalog
├── MainActivity.kt                  # Edge-to-edge NavHost, onboarding, shortcuts & App Lock
├── di/AppContainer.kt               # Manual DI container (DB, Preferences, Repo, Timer, lock, Health Connect)
├── data/
│   ├── local/
│   │   ├── AscendDatabase.kt        # Room DB (6 entities, v3 schema export enabled)
│   │   ├── Converters.kt            # Enum type converters, including ExerciseTrackingType
│   │   ├── SeedData.kt              # 31 starter exercises + 3 PPL templates
│   │   ├── dao/Daos.kt              # ExerciseDao, RoutineDao, WorkoutDao, BodyMetricDao
│   │   └── entity/Entities.kt       # Room entities, tracking fields & @Relation wrappers
│   ├── preferences/UserPreferences.kt # SharedPreferences + StateFlows (settings, profile, mesocycle)
│   ├── repository/AscendRepository.kt # Transactional DB operations, swaps, sync & PR detection
│   └── security/                    # AppLockManager and Keystore-backed LockSecretsStore
├── domain/
│   ├── ai/AiRoutineCodec.kt         # Prompt builder & resilient AI JSON importer
│   ├── analytics/TrainingAnalytics.kt # Heatmap, streaks, readiness & mesocycle calculations
│   ├── export/DataExportCodec.kt    # Full JSON snapshot serializer/decoder
│   ├── model/Enums.kt               # MuscleGroup, Equipment, SetType, ExerciseTrackingType, etc.
│   ├── overload/OverloadAdvisor.kt  # Progression and deload suggestions
│   ├── security/PinHasher.kt        # PBKDF2 PIN hashing and verification
│   └── util/                        # WorkoutMath, PrRecalculator, RoutineSorter, plates, warm-ups
├── health/HealthConnectSyncManager.kt # On-device session and weight sync
├── timer/WorkoutTimerManager.kt     # Elapsed-realtime countdowns, beep, vibration, alerts
├── widget/AscendWorkoutWidget.kt    # Glance widget, live Room state & CompleteNextSetAction
├── tile/AscendQuickTileService.kt   # Quick Settings shortcuts through WorkoutShortcut
└── ui/
    ├── theme/Theme.kt               # Minimal Material 3 dark palette + Dynamic Color
    ├── components/                  # CommonComponents and WorkoutToolsSheets
    ├── viewmodel/                   # WorkoutViewModel, RoutinesViewModel, ProgressAndLibraryViewModel
    └── screens/                     # PhysiqueSetup, Workout, Routines, AiRoutine, Exercises, Progress, Settings
```

All features live in the existing `app` module. The workout sheets in `ui/components/WorkoutToolsSheets.kt` use `domain/util/PlateCalculator.kt`, `domain/util/WarmupGenerator.kt`, and the interval modes in `timer/WorkoutTimerManager.kt`. Analytics live in `domain/analytics/TrainingAnalytics.kt`; progression logic lives in `domain/overload/OverloadAdvisor.kt`; historical PR flags come from `domain/util/PrRecalculator.kt`. Android integration entry points are `health/HealthConnectSyncManager.kt`, `widget/AscendWorkoutWidget.kt`, and `tile/AscendQuickTileService.kt`.

### Room Database Schema

Room schema v3 retains all six tables. `MIGRATION_1_2` adds nullable `supersetGroup` to routine exercises and workout sets, adds `setType` with default `WORKING`, and marks existing warm-ups as `WARMUP`. `MIGRATION_2_3` adds exercise `cueNotes` (default `""`) and `trackingType` (default `WEIGHT_REPS`), backfills cardio and known timed movements, and adds nullable set `durationSeconds`/`distanceMeters` plus default-false `isRepPr`/`isVolumePr`. Exported schemas `1`, `2`, and `3` live under `app/schemas/`. AI routine JSON stays at version 1 and accepts an optional exercise-level `supersetGroup` from 1 through 6 and an optional `trackingType`.

- `exercises` — Built-in & custom movements (`muscleGroup`, `equipment`, `instructions`, `cueNotes`, `trackingType`, `defaultRestSeconds`)
- `routine_templates` & `routine_exercises` — Ordered routine templates with target sets, rep ranges, rest durations, and superset groups
- `workout_sessions` & `workout_sets` — Active/completed sessions and sets with canonical `weightKg`, `reps`, `rpe`, `durationSeconds`, metric `distanceMeters`, `isWarmup`/`setType`, completion time, and `isPr`/`isRepPr`/`isVolumePr`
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
          "trackingType": "WEIGHT_REPS",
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

`trackingType` is optional and is not part of the generated prompt schema; accepted values are `WEIGHT_REPS`, `TIMED`/`ISOMETRIC`/`TIME`, and `CARDIO`/`DISTANCE`. Existing catalog matches keep their saved tracking type.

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

### Unit Tests and Lint
Unit tests live under `app/src/test/java/com/ascend/workout/` (`WorkoutMathTest`, `RoutineSorterTest`, `PinHasherTest`, `AiRoutineCodecTest`, `OverloadAdvisorTest`, `PlateCalculatorAndWarmupTest`, `DataExportCodecTest`, `PrRecalculatorTest`, and `TrainingAnalyticsTest`), and instrumented Room migration tests for `v1 → v2` and `v2 → v3` live under `app/src/androidTest/java/com/ascend/workout/AscendMigrationTest.kt`:

```bash
./gradlew testDebugUnitTest lintDebug
```

Current verification: all 42 JVM tests pass with 0 failures, and `lintDebug` reports 0 errors with 41 advisory warnings (dependency/SDK versions, SharedPreferences suggestions, API 31 widget attributes, and launcher-icon/resource-qualifier recommendations). Instrumented migration tests require a device or emulator and are not part of this command.

---

## License

Licensed under the MIT License — see [LICENSE](LICENSE).
