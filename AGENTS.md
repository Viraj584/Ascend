# AGENTS.md — Ascend Android Gym Workout Tracker

Guidance for AI coding agents working in `/home/dihnald/VibeProjects/Ascend`.

## 1. Project Overview

- **App**: Ascend (`com.ascend.workout`), an offline-first Native Android gym workout tracker.
- **Stack**: Kotlin `2.2.10` (AGP built-in Kotlin), Jetpack Compose (Material 3 dark-first UI, Compose BOM `2024.10.01`), Room `2.8.5` (KSP `2.3.14`), Kotlinx Serialization `1.7.3`, Navigation Compose `2.8.4`.
- **Android SDK / Gradle**: AGP `9.5.3`, Gradle `9.9.0`, `minSdk = 28`, `targetSdk = 35`, `compileSdk = 35`, Java `17`. Versions are managed in `gradle/libs.versions.toml`.
- **Dependency Injection**: Manual DI via `AscendApplication` -> `di/AppContainer.kt` (`database`, `preferences`, `repository`, `timerManager`) and `ViewModelProvider.Factory` companions on each ViewModel.

## 2. Repository Map

All Kotlin sources live under `app/src/main/java/com/ascend/workout/`:

- **Entry & DI**:
  - `AscendApplication.kt` — initializes `AppContainer` and runs `repository.ensureSeeded()` on startup.
  - `MainActivity.kt` — `FragmentActivity` with `enableEdgeToEdge()`, runtime `POST_NOTIFICATIONS` check (Android 13+), first-launch `onboarding_setup` (`PhysiqueSetupScreen`), bottom navigation (`Workout`, `Routines`, `Exercises`, `Progress`), `ai_wizard` and `profile_edit` routes, `SettingsSheetContent` modal, and `AppLockScreen` overlay on cold launch / background return.
  - `di/AppContainer.kt` (`database`, `preferences`, `repository`, `timerManager`, `appLockManager`)
- **Data Layer (`data/`)**:
  - `data/local/AscendDatabase.kt` — Room database (`ascend_workout.db`, `exportSchema = true` to `app/schemas`).
  - `data/local/Converters.kt` — Room `TypeConverter`s for `MuscleGroup`, `Equipment`, `RoutineSource`.
  - `data/local/entity/Entities.kt` — `ExerciseEntity`, `RoutineTemplateEntity`, `RoutineExerciseEntity`, `WorkoutSessionEntity`, `WorkoutSetEntity`, `BodyMetricEntity`, and Room `@Relation` wrappers.
  - `data/local/dao/Daos.kt` — `ExerciseDao`, `RoutineDao`, `WorkoutDao`, `BodyMetricDao`.
  - `data/local/SeedData.kt` — 31 starter exercises and 3 starter PPL routines.
  - `data/preferences/UserPreferences.kt` — `SharedPreferences` + `StateFlow<AppSettings>` (`weightUnit`, `defaultRestSeconds`, `timerSoundEnabled`, `timerVibrationEnabled`, `themeMode`, `dynamicColorEnabled`, `appLockEnabled`, `biometricLockEnabled`, `hasBackupPin`) and `StateFlow<PhysiqueProfile>` + `hasCompletedOnboarding`.
  - `data/security/AppLockManager.kt` — AndroidX `BiometricPrompt` wrapper and app-lock lifecycle state.
  - `data/repository/AscendRepository.kt` — single source of truth for DB transactions, seeding, active/completed workouts, PR detection, routine CRUD, AI routine import, body metrics, and starting weight baseline seeding.
- **Domain Layer (`domain/`)**:
  - `domain/model/Enums.kt` — `MuscleGroup`, `Equipment`, `WeightUnit`, `RoutineSource`, `BiologicalSex`, `AppThemeMode` (with `fromFlexible` parsers for AI JSON resilience).
  - `domain/util/WorkoutMath.kt` — `kg`/`lbs` and `cm`/`ft-in` conversions, Epley 1RM (`estimatedOneRepMaxKg`), BMI (`calculateBmi`), Mifflin-St Jeor BMR (`estimatedBmrKcal`), number & duration formatting.
  - `domain/util/RoutineSorter.kt` — day-aware routine ordering (`Day N` → weekday → split order → creation order).
  - `domain/security/PinHasher.kt` — PBKDF2WithHmacSHA256 salted PIN hashing and constant-time verification.
  - `domain/ai/AiRoutineCodec.kt` — guided LLM prompt generator (`buildPrompt`) and resilient JSON parser/validator (`parseAndValidate`) for importing routines from external LLMs via clipboard.
  - `domain/export/DataExportCodec.kt` — full JSON backup serializer (`AscendBackupSnapshot`).
- **Timer (`timer/`)**:
  - `timer/WorkoutTimerManager.kt` — `SystemClock.elapsedRealtime()`-based countdown timer with vibration, `ToneGenerator` beep, and high-priority Android notifications.
- **UI Layer (`ui/`)**:
  - `ui/theme/Theme.kt` — `AscendColors`, `AscendTheme(themeMode, dynamicColor)` (Material 3 Light & Dark palettes following system mode by default with manual `System`/`Light`/`Dark` override and optional Android 12+ Dynamic Color; documented in `DESIGN.md`).
  - `ui/components/CommonComponents.kt` — `AscendCard`, `PillBadge`, `StatTile`, `TrendLineChart`.
  - `ui/viewmodel/` — `WorkoutViewModel.kt`, `RoutinesViewModel.kt`, `ProgressAndLibraryViewModel.kt`.
  - `ui/screens/` — `PhysiqueSetupScreen.kt`, `AppLockScreen.kt`, `WorkoutScreen.kt`, `RoutinesScreen.kt`, `AiRoutineScreen.kt`, `ExercisesScreen.kt`, `ProgressScreen.kt`, `SettingsSheet.kt`.
- **Unit Tests (`app/src/test/java/com/ascend/workout/`)**:
  - `WorkoutMathTest.kt`, `AiRoutineCodecTest.kt`, `RoutineSorterTest.kt`, `PinHasherTest.kt`.

## 3. Core Invariants & Conventions

1. **Canonical Units**: All database weights and body lengths MUST be stored in metric (`weightKg`, `waistCm`, `chestCm`, `armCm`, `thighCm`). Convert to/from `WeightUnit` (`KG` / `LBS`) only at the UI/ViewModel boundary via `WorkoutMath`.
2. **Offline-First & Zero Network Calls**: The app requires no backend or network permissions. External AI routine generation works strictly via clipboard prompt copy + JSON paste (`AiRoutineCodec`).
3. **Room Schema & Transactions**: Keep multi-table writes (`saveRoutine`, `importAiRoutines`, `startWorkoutFromRoutine`, `toggleSetCompleted`, `finishActiveWorkout`) inside `db.withTransaction { ... }`. If you modify any `@Entity`, bump the `AscendDatabase` version and add a `Migration` (do not rely on destructive fallback).
4. **AI JSON Import Compatibility**: `AiRoutineCodec.parseAndValidate` supports `{ "schemaVersion": 1, "routines": [...] }`, single routine objects, or JSON arrays, strips markdown code fences, matches existing exercises case-insensitively, and creates custom `ExerciseEntity` rows for unrecognized names. Preserve this forgiving behavior when extending the schema.
5. **Rest Timer Accuracy**: Always derive countdowns from `SystemClock.elapsedRealtime()` rather than accumulating `delay()` ticks so timer state remains accurate across recompositions or brief backgrounding.
6. **UI Style**: Keep dark-first Material 3 tokens from `AscendColors` and `fontFeatureSettings = "tnum"` on numeric inputs, timers, and counters.
7. **App lock and PIN retries.** Submit a complete PIN once through `UserPreferences.verifyBackupPin`. Preferences persist the failure count and retry deadline across activity and process recreation. Five failures trigger a 30-second cooldown. Keep backup sharing on the normal background-lock path.
8. **Android backup rules.** Keep `app/src/main/res/xml/backup_rules.xml` and `data_extraction_rules.xml` aligned. Both exclude the database domain and `ascend_prefs.xml`, including for cloud backup and device transfer on Android 12+. User-initiated JSON export is handled separately.

## 4. Phased Roadmap Context

- **Implemented (v1)**: Live workout logger, rest timer, routine CRUD, AI Prompt → JSON routine importer, searchable exercise library + custom exercises, progress analytics + workout history + body metrics log, unit switching, JSON backup export.
- **Planned (Phase 2 — see `README.md`)**:
  1. Progressive overload suggestions
  2. Plate calculator & warm-up set generator
  3. Supersets, drop sets & circuit/EMOM timers
  4. Android Health Connect & smartwatch sync
  5. Home screen widget & Quick Settings tile

## 5. Verification & Tooling Notes

- A convenience build script `./build-apk.sh` (`debug` or `release`, optional `--skip-tests` / `--install`) auto-discovers a compatible JDK (`17`–`25`, avoiding system JDK `27+`) and the Android SDK, uses local Gradle `9.9.0` (`/usr/bin/gradle`) if the wrapper archive is not cached, generates `local.properties` if missing, runs `testDebugUnitTest`, and copies the output APK into `dist/`.
- The Gradle wrapper (`./gradlew`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`) is configured for Gradle `9.9.0` matching AGP `9.5.3` (with AGP built-in Kotlin and KSP `2.3.14`; do not re-add `org.jetbrains.kotlin.android` to `app/build.gradle.kts`). `.idea/gradle.xml` is configured for local `/usr/share/java/gradle` (`9.9.0`) for instant Android Studio sync.
- Unit tests (`WorkoutMathTest`, `AiRoutineCodecTest`) live in `app/src/test/java/com/ascend/workout/` and run via `./build-apk.sh` or `gradle testDebugUnitTest`.
- For GitHub releases, increment `versionCode` and `versionName` in `app/build.gradle.kts` and update `CHANGELOG.md`. Version 1.0.1 uses code 2. Run `./gradlew testDebugUnitTest assembleRelease` without the local signing flag, sign the unsigned APK with the project release key, and compare its certificate SHA-256 digest with the previous published APK using `apksigner verify --print-certs`. The convenience script’s release build uses the local debug key.
- Always update `AGENTS.md` if you add new modules, change DI/database architecture, or complete Phase 2 features.
