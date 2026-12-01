# Changelog

All notable changes to **Ascend** (`com.ascend.workout`) are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Planned

- Direct smartwatch sync.

## [1.1.0] - 2026-12-01

### Added

- Progressive overload suggestions, a plate calculator and warm-up set generation in the workout logger.
- Superset groups, drop sets, and EMOM and circuit timers.
- On-device Health Connect sync for workout sessions and body weight.
- A home screen widget and Quick Settings tile for opening workouts.
- Room schema v2 and a migration that preserves existing warm-up sets.

### Changed

- Workout history caches set ordering. The logger synchronizes weight and rep fields without launching a coroutine per field.
- Refreshed all six README screenshots using the starter routines on Android 17.

## [1.0.1] - 2026-11-30

### Fixed
- Enforce PIN retry limits across app restarts and activity recreation.
- Apply the background lock when sharing a workout backup.
- Exclude workout data, profile preferences, and PIN verification data from Android backup and device transfer.

## [1.0.0] - 2026-11-30

Initial release (`versionCode = 1`). First public snapshot of the offline-first workout tracker.

### Added

**Physique & onboarding**
- Skippable first-launch onboarding capturing current weight (`kg` / `lbs`), height (`cm` / `ft-in`), age, biological sex, primary goal, training experience, weekly frequency (2-6 days), available equipment, and injuries/focus notes.
- Editable profile from Settings or Progress at any time.
- Automatic Body Log baseline seeding; starting vs. current weight, BMI, and Mifflin-St Jeor BMR calculations.

**Live workout logger & rest timer**
- Start an empty session or launch directly from any routine template.
- Log working and warm-up sets with weight, reps, optional RPE, and previous-session hints (e.g. `Last: 80 kg x 8`).
- Automatic Personal Record (PR) detection using the Epley 1RM formula.
- Elapsed-realtime rest countdown (`SystemClock.elapsedRealtime()`) with -15s / +15s adjustment, pause/resume, skip, vibration, tone alert, and high-priority Android notifications.

**Routine templates & AI Routine Builder**
- 31 pre-seeded movements and a 3-day Push / Pull / Legs split.
- Full create, edit, reorder, duplicate, and delete support for routine templates.
- Copy-prompt / paste-JSON workflow with external LLMs: prompts embed the physique profile, equipment, constraints, local exercise catalog, and strict JSON schema.
- Forgiving `schemaVersion: 1` importer accepting wrapped objects, JSON arrays, single routines, and markdown code fences; case-insensitive exercise matching, custom exercise creation, pre-save editing, and atomic Room import.

**Exercise library, analytics & body log**
- Searchable exercise catalog filterable by muscle group and equipment; custom exercises with form cues and per-exercise estimated 1RM progression charts.
- Lifetime workout KPIs, weekly volume trend chart, inspectable session history, and bodyweight / body-fat / circumference log.

**Settings, privacy & UX**
- Full JSON backup export through the Android share sheet.
- System / Light / Dark themes with manual override and optional Android 12+ Material You Dynamic Color; dark-first Material 3 palette with tabular figures for timers, weights, reps, and analytics.
- App Lock with AndroidX Biometric fingerprint unlock and PBKDF2-salted backup PIN.

**Engineering**
- Offline-first single-activity architecture with manual DI (`AppContainer`) and no network permissions or backend dependencies.
- Room database with six entities, exported schemas, transactional multi-table writes, and canonical metric storage (`kg`, `cm`) converted at the UI/ViewModel boundary.
- Build tooling: Gradle 9.9.0, AGP 9.5.3, Kotlin 2.2.10, KSP 2.3.14, `build-apk.sh` helper, and unit tests for workout math, AI codec, routine sorting, and PIN hashing.

### Changed
- Nothing (initial release).

### Fixed
- Nothing (initial release).

[Unreleased]: https://github.com/rushabhp-droid/Ascend/compare/v1.1.0...HEAD
[1.1.0]: https://github.com/rushabhp-droid/Ascend/releases/tag/v1.1.0
[1.0.1]: https://github.com/rushabhp-droid/Ascend/releases/tag/v1.0.1
[1.0.0]: https://github.com/rushabhp-droid/Ascend/releases/tag/v1.0.0
