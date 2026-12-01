# Ascend — Offline-First Android Gym Workout Tracker

**Ascend** (`com.ascend.workout`) is a 100% offline-first Native Android gym workout tracker built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, and **Kotlinx Serialization**. Designed around a minimal, warm-charcoal Material You dark UI, it pairs zero-friction set logging with an **AI Prompt → JSON Routine Importer** so you can generate custom splits with any external LLM without accounts, subscriptions, or network permissions.

Install the signed APK on Android 9 or newer. Version 1.0.1 updates the published 1.0.0 release in place and keeps your workout history. [Download Ascend 1.0.1](https://github.com/rushabhp-droid/Ascend/releases/download/v1.0.1/Ascend-1.0.1.apk)

---

## Screenshots

Tap a screenshot to view it at full resolution. The workout history and physique measurements are sample data.

| Workout | Live workout & rest timer | Progress |
| :---: | :---: | :---: |
| [![Workout home with options to start an empty session or a Push/Pull/Legs routine](docs/screenshots/workout.webp)](docs/screenshots/workout.webp) | [![Bench press log with one set complete and the rest timer counting down](docs/screenshots/logger.webp)](docs/screenshots/logger.webp) | [![Progress dashboard with workout totals and a six-week training volume chart](docs/screenshots/progress.webp)](docs/screenshots/progress.webp) |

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
- Elapsed-realtime rest countdown timer (`SystemClock.elapsedRealtime()`) with `-15s` / `+15s`, pause/resume, skip, vibration, tone alert, and Android notifications.

### 3. Routine Templates & AI Routine Builder
- Pre-seeded with 31 movements and a 3-day Push / Pull / Legs split.
- Full create, edit, reorder, duplicate, and delete support.
- **Copy Prompt → Paste JSON Workflow**:
  - Builds a tailored prompt embedding your physique profile, equipment, constraints, Ascend's local exercise catalog, and strict JSON schema.
  - Paste the JSON reply from ChatGPT, Claude, Gemini, or any local model; Ascend strips markdown fences, matches existing exercises case-insensitively, flags any new custom movements, lets you edit before saving, and imports everything atomically into Room.

### 4. Exercise Library, Analytics & Body Log
- Searchable exercise catalog filterable by muscle group and equipment, with custom exercise creation, form cues, and per-exercise estimated 1RM progression charts.
- Lifetime workout KPIs, weekly volume trend chart, inspectable session history, and a bodyweight/body-fat/circumference log.
- System, Light, and Dark themes with optional Material You Dynamic Color on Android 12+.

### App Lock & Backups

- With App Lock enabled, unlock with your backup PIN or fingerprint. Five incorrect PIN submissions trigger a 30-second PIN cooldown. Restarting Ascend preserves the retry count and any active cooldown.
- Export a full JSON backup through the Android share sheet in Settings. If sharing sends Ascend to the background, App Lock requires authentication when you return.
- Android cloud backup and device-to-device transfer exclude the workout database and app preferences, including your profile and PIN verification data.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.2.10` (AGP built-in Kotlin) |
| **UI** | Jetpack Compose (Compose BOM `2024.10.01`), Material 3, Navigation Compose `2.8.4` |
| **Database** | Room `2.8.5` (KSP `2.3.14`, exported schemas in `app/schemas/`) |
| **Serialization** | `kotlinx-serialization-json` `1.7.3` |
| **Build System** | AGP `9.5.3`, Gradle `9.9.0`, Java `17` bytecode (`minSdk = 28`, `targetSdk = 35`) |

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

### Room Database Schema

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
1. Open `/home/dihnald/VibeProjects/Ascend` in **Android Studio** (`2026.2.2+` / AGP `9.5.3`, Gradle `9.9.0`, `compileSdk = 35`, `minSdk = 28`).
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
Unit tests live under `app/src/test/java/com/ascend/workout/` (`WorkoutMathTest`, `AiRoutineCodecTest`):

```bash
gradle testDebugUnitTest
```

---

## Phase 2 Roadmap

1. Progressive overload suggestions (auto-weight/rep targets from recent RPE & rep ranges)
2. Plate calculator & warm-up set generator
3. Supersets, drop sets & circuit/EMOM timers
4. Android Health Connect & smartwatch sync
5. Home screen widget & Quick Settings tile

---

## License

No license file is currently included in this repository; add a `LICENSE` file (for example MIT or Apache-2.0) before public distribution.
