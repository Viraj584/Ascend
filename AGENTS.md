# AGENTS.md — Ascend Android Gym Workout Tracker

Guidance for AI coding agents working in `/home/dihnald/VibeProjects/Ascend`.

## 1. Project Overview

- **App**: Ascend (`com.ascend.workout`), an offline-first Native Android gym workout tracker.
- **Stack**: Kotlin `2.2.10` (AGP built-in Kotlin), Jetpack Compose (Material 3 dark-first UI, Compose BOM `2025.05.00`), Room `2.8.5` (KSP `2.3.14`), Kotlinx Serialization `1.8.1`, Navigation Compose `2.8.4`.
- **Android SDK / Gradle**: AGP `9.5.3`, Gradle `9.9.0`, `minSdk = 28`, `targetSdk = 35`, `compileSdk = 37`, Java `17`. Versions are managed in `gradle/libs.versions.toml`.
- **Dependency Injection**: Manual DI via `AscendApplication` -> `di/AppContainer.kt` (`database`, `preferences`, `repository`, `timerManager`) and `ViewModelProvider.Factory` companions on each ViewModel.

## 2. Repository Map

All Kotlin sources live under `app/src/main/java/com/ascend/workout/`:

- **Entry & DI**:
  - `AscendApplication.kt` — initializes `AppContainer` and runs `repository.ensureSeeded()` on startup.
  - `MainActivity.kt` — `FragmentActivity` with `enableEdgeToEdge()`, runtime `POST_NOTIFICATIONS` check (Android 13+), first-launch `onboarding_setup` (`PhysiqueSetupScreen`), bottom navigation (`Workout`, `Routines`, `Exercises`, `Progress`), `ai_wizard` and `profile_edit` routes, `SettingsSheetContent` modal, and `AppLockScreen` overlay on cold launch / background return.
  - `di/AppContainer.kt` (`database`, `preferences`, `repository`, `timerManager`, `appLockManager`, `healthSyncManager`)
- **Data Layer (`data/`)**:
  - `data/local/AscendDatabase.kt` — Room database (`ascend_workout.db`, `exportSchema = true` to `app/schemas`).
  - `data/local/Converters.kt` — Room `TypeConverter`s for `MuscleGroup`, `Equipment`, `RoutineSource`.
  - `data/local/entity/Entities.kt` — `ExerciseEntity`, `RoutineTemplateEntity`, `RoutineExerciseEntity`, `WorkoutSessionEntity`, `WorkoutSetEntity`, `BodyMetricEntity`, and Room `@Relation` wrappers.
  - `data/local/dao/Daos.kt` — `ExerciseDao`, `RoutineDao`, `WorkoutDao`, `BodyMetricDao`.
  - `data/local/SeedData.kt` — 31 starter exercises and 3 starter PPL routines.
  - `data/preferences/UserPreferences.kt` — `SharedPreferences` + `StateFlow<AppSettings>` (`weightUnit`, `defaultRestSeconds`, `timerSoundEnabled`, `timerVibrationEnabled`, `themeMode`, `dynamicColorEnabled`, `appLockEnabled`, `biometricLockEnabled`, `hasBackupPin`) and `StateFlow<PhysiqueProfile>` + `hasCompletedOnboarding`.
  - `data/security/AppLockManager.kt` — AndroidX `BiometricPrompt` wrapper and app-lock lifecycle state.
  - `data/security/LockSecretsStore.kt` — AndroidKeyStore AES-256-GCM encrypted store for PIN hash/salt & retry deadlines.
  - `data/repository/AscendRepository.kt` — single source of truth for DB transactions, seeding, active/completed workouts, bodyweight-aware PR detection/recalculation, backup import/restore, routine CRUD, AI routine import, body metrics, and starting weight baseline seeding.
- **Domain Layer (`domain/`)**:
  - `domain/model/Enums.kt` — `MuscleGroup`, `Equipment`, `WeightUnit`, `RoutineSource`, `BiologicalSex`, `AppThemeMode`, `SetType`, `TimerMode` (with `fromFlexible` parsers for AI JSON resilience).
  - `domain/util/WorkoutMath.kt` — `kg`/`lbs` (`0.25 kg` / `0.5 lb` snapped formatting) and `cm`/`ft-in` conversions, Epley 1RM (capped at 15 reps, optional RPE-adjusted `rpe`), `effectiveLoadKg` for bodyweight movements, BMI (`calculateBmi`), Mifflin-St Jeor BMR (`estimatedBmrKcal`), number & duration formatting.
  - `domain/util/PrRecalculator.kt` — chronological historical PR recalculation across sessions.
  - `domain/util/RoutineSorter.kt` — day-aware routine ordering (`Day N` → weekday → split order → creation order).
  - `domain/security/PinHasher.kt` — PBKDF2WithHmacSHA256 salted PIN hashing and constant-time verification.
  - `domain/ai/AiRoutineCodec.kt` — guided LLM prompt generator (`buildPrompt` with optional 4-week history summary) and resilient JSON parser/validator (`parseAndValidate`) for importing routines from external LLMs via clipboard.
  - `domain/export/DataExportCodec.kt` — versioned JSON backup serializer & validator/decoder (`AscendBackupSnapshot`).
- **Timer (`timer/`)**:
  - `timer/WorkoutTimerManager.kt` — `SystemClock.elapsedRealtime()`-based countdown timer (Rest, EMOM, Circuit) with vibration, `ToneGenerator` beep, `AlarmManager` completion trigger, and notifications.
  - `timer/RestTimerService.kt` & `timer/RestTimerAlarmReceiver.kt` — `specialUse` foreground service for live countdown lock-screen controls (`-15s`, `+15s`, `Skip`) and Doze wakeup alarm receiver.
- **UI Layer (`ui/`)**:
  - `ui/theme/Theme.kt` — `AscendColors`, `AscendTheme(themeMode, dynamicColor)` (Material 3 Light & Dark palettes + Android 12+ Dynamic Color enabled by default and refreshed on wallpaper color changes; documented in `DESIGN.md`).
  - `ui/components/CommonComponents.kt` — `AscendCard`, `PillBadge`, `StatTile`, `TrendLineChart`.
  - `ui/viewmodel/` — `WorkoutViewModel.kt`, `RoutinesViewModel.kt`, `ProgressAndLibraryViewModel.kt`.
  - `ui/screens/` — `PhysiqueSetupScreen.kt`, `AppLockScreen.kt`, `WorkoutScreen.kt`, `RoutinesScreen.kt`, `AiRoutineScreen.kt`, `ExercisesScreen.kt`, `ProgressScreen.kt`, `SettingsSheet.kt`.
- **Unit & Migration Tests**:
  - `app/src/test/java/com/ascend/workout/` — `WorkoutMathTest.kt`, `AiRoutineCodecTest.kt`, `RoutineSorterTest.kt`, `PinHasherTest.kt`, `OverloadAdvisorTest.kt`, `PlateCalculatorAndWarmupTest.kt`, `DataExportCodecTest.kt`, `PrRecalculatorTest.kt`.
  - `app/src/androidTest/java/com/ascend/workout/AscendMigrationTest.kt` — Room `MigrationTestHelper` validation (`v1` → `v2`).

## 3. Core Invariants & Conventions

1. **Canonical Units**: All database weights and body lengths MUST be stored in metric (`weightKg`, `waistCm`, `chestCm`, `armCm`, `thighCm`). Convert to/from `WeightUnit` (`KG` / `LBS`) only at the UI/ViewModel boundary via `WorkoutMath`.
2. **Offline-First & Zero Network Calls**: The app requires no backend or network permissions. External AI routine generation works strictly via clipboard prompt copy + JSON paste (`AiRoutineCodec`).
3. **Room Schema & Transactions**: Keep multi-table writes (`saveRoutine`, `importAiRoutines`, `startWorkoutFromRoutine`, `toggleSetCompleted`, `finishActiveWorkout`) inside `db.withTransaction { ... }`. If you modify any `@Entity`, bump the `AscendDatabase` version and add a `Migration` (do not rely on destructive fallback).
4. **AI JSON Import Compatibility**: `AiRoutineCodec.parseAndValidate` supports `{ "schemaVersion": 1, "routines": [...] }`, single routine objects, or JSON arrays, strips markdown code fences, matches existing exercises case-insensitively, and creates custom `ExerciseEntity` rows for unrecognized names. Preserve this forgiving behavior when extending the schema.
5. **Rest Timer Accuracy**: Always derive countdowns from `SystemClock.elapsedRealtime()` rather than accumulating `delay()` ticks so timer state remains accurate across recompositions or brief backgrounding.
6. **UI Style**: Keep dark-first Material 3 tokens from `AscendColors` and `fontFeatureSettings = "tnum"` on numeric inputs, timers, and counters.
7. **App lock and PIN retries.** Submit a complete PIN once through `UserPreferences.verifyBackupPin`. Preferences persist the failure count and retry deadline across activity and process recreation. Five failures trigger a 30-second cooldown. Keep backup sharing on the normal background-lock path.
8. **Android backup rules.** Keep `app/src/main/res/xml/backup_rules.xml` and `data_extraction_rules.xml` aligned. Both exclude the database domain, `ascend_prefs.xml`, and `ascend_lock_secrets.xml`, including for cloud backup and device transfer on Android 12+. User-initiated JSON export is handled separately.

## 4. Phase 2 implementation

All packages below belong to the existing `app` Gradle module.

- **Schema and JSON.** `AscendDatabase.kt` registers `MIGRATION_1_2`. Preserve the nullable integer `supersetGroup` in both `routine_exercises` and `workout_sets`, the SQL default `WORKING` for `workout_sets.setType`, and the backfill of legacy `isWarmup = 1` rows to `WARMUP`. Compare changes against `app/schemas/com.ascend.workout.data.local.AscendDatabase/{1,2}.json`. Keep `isWarmup` consistent with `SetType.WARMUP` when editing a set. JSON backup includes groups and set types. AI routine JSON remains version 1 and ignores group values outside 1–6.
- **Progressive Overload Advisor.** `domain/overload/OverloadAdvisor.kt` uses completed positive-rep sets, excludes warm-ups, and prefers working sets over drop sets. `WorkoutViewModel` supplies routine targets (fallback 8–12), history and display unit. Preserve equipment-specific increments, rep progression and high-RPE hold behavior.
- **Plate Calculator & Warm-up Generator.** `domain/util/PlateCalculator.kt` greedily loads matching plates per side in the display unit. `domain/util/WarmupGenerator.kt` returns canonical kg. `ui/components/WorkoutToolsSheets.kt` remembers calculations by target, bar and unit. The repository replaces pending warm-ups transactionally, preserving completed warm-ups and group membership.
- **Supersets, drop sets and intervals.** `RoutinesScreen` and `WorkoutScreen` expose grouping. The repository carries template groups into session sets and seeds a drop set from 80% of the previous positive load rounded to 0.5 kg. `WorkoutTimerManager.kt` handles rest, EMOM and circuit modes using elapsed-realtime deadlines. Interval setup supports 1–30 rounds, 10–300 seconds of work and 0–300 seconds of circuit rest. EMOM forces rest to zero.
- **Health Connect.** `health/HealthConnectSyncManager.kt` uses `androidx.health.connect:connect-client:1.1.0` via `AppContainer.healthSyncManager`. Settings handles consent and sync. Keep IPC on device, check provider availability and grants, and preserve stable session/metric client record IDs. Manual sync exports up to 40 sessions and 50 weights, reads one page of external weights over 30 days and counts one page of external sessions over 14 days. Weight import skips records within five minutes of an existing local timestamp. Auto-export requires the preference and all four exercise/weight read/write grants.
- **Glance Home Screen Widget.** `widget/AscendWorkoutWidget.kt` contains the widget, receiver and shortcut intent constants. Dependencies are `androidx.glance:glance-appwidget:1.1.1` and `androidx.glance:glance-material3:1.1.1`. `res/xml/ascend_widget_info.xml` declares a resizable 3×2 home widget with periodic updates disabled. `res/layout/widget_ascend_placeholder.xml` supplies its initial layout. With App Lock off, the widget reads a Room snapshot on IO before `provideContent`. `WorkoutViewModel` calls `AscendWorkoutWidget.refresh` after `toggleSetCompleted`, `addSet`, `insertWarmupSets` and `deleteSet`. The helper requests a Glance update via `updateAll`. An active composition can still render its captured snapshot until Glance runs `provideGlance` again.
- **Quick Settings Tile.** `tile/AscendQuickTileService.kt` checks App Lock when listening starts. With App Lock off, both shortcuts open the active workout, start the first routine from `RoutineSorter.sortByDay`, or open Workout if neither exists. The manifest protects the tile service with `BIND_QUICK_SETTINGS_TILE`. On Android 14+ it launches an explicit activity via an immutable pending intent.
- **App Lock boundary.** When `appLockEnabled` is true, the widget and tile skip the workout and routine queries and offer a generic open action. `MainActivity` requests a widget refresh and a tile listening update when that preference changes. Treat shortcut extras on launch and in new intents as untrusted. The command handler leaves the command pending while `isLocked` is true and checks onboarding before starting a routine after unlock.

## 5. Verification & Tooling Notes

- A convenience build script `./build-apk.sh` (`debug` or `release`, optional `--skip-tests` / `--install`) auto-discovers a compatible JDK (`17`–`25`, avoiding system JDK `27+`) and the Android SDK, uses local Gradle `9.9.0` (`/usr/bin/gradle`) if the wrapper archive is not cached, generates `local.properties` if missing, runs `testDebugUnitTest`, and copies the output APK into `dist/`.
- The Gradle wrapper (`./gradlew`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`) is configured for Gradle `9.9.0` matching AGP `9.5.3` (with AGP built-in Kotlin and KSP `2.3.14`; do not re-add `org.jetbrains.kotlin.android` to `app/build.gradle.kts`). `.idea/gradle.xml` is configured for local `/usr/share/java/gradle` (`9.9.0`) for instant Android Studio sync.
- `OverloadAdvisorTest` covers history filtering and load/rep/hold decisions. `PlateCalculatorAndWarmupTest` covers kg/lb loads, empty bars, inexact targets and warm-up conversions. `AiRoutineCodecTest` covers valid and out-of-range superset groups. The JVM tests live in `app/src/test/java/com/ascend/workout/` and run via `./build-apk.sh` or `gradle testDebugUnitTest`.
- For GitHub releases, increment `versionCode` and `versionName` in `app/build.gradle.kts` and update `CHANGELOG.md`. Version 1.2.0 uses code 4. Run `./gradlew testDebugUnitTest assembleRelease` without the local signing flag, sign the unsigned APK with the project release key, and compare its certificate SHA-256 digest with the previous published APK using `apksigner verify --print-certs`. The convenience script’s release build uses the local debug key.
- Always update `AGENTS.md` if you add new modules, change DI/database architecture, or complete Phase 2 features.

## 6. Screenshots and security review

- Capture README screenshots from an isolated emulator profile with starter data. Update the gallery captions when the visible workout or progress state changes.
- The launch security review identified that an external caller can request a routine start through the exported launcher. The lock delays execution until unlock. Review this path when changing shortcut handling.
- The scanned release inventory included Guava 31.1-android with three OSV advisories. Recheck the resolved release inventory after dependency updates. Keep raw scan results and generated reports in the ignored `out/` directory.
