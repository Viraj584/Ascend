# Design System: Ascend — Minimal Material 3 Gym Tracker
**Project ID:** `13503682878620758988`

## 1. Visual Theme & Atmosphere
Quiet, focused, utilitarian Material 3 dark interface inspired by modern Android Material You utilities. The atmosphere favors warm obsidian charcoal surfaces, soft tonal elevation layers, pill-shaped active indicators, and clean filled rectangular inputs over harsh neon accents or heavy drop shadows. Built for distraction-free gym logging and quick one-handed navigation.

Ascend follows the system appearance by default. Settings offers Light and Dark overrides and optional wallpaper-derived colors on Android 12 and later. The [README gallery](README.md#screenshots) shows the light appearance.

## 2. Dark Color Palette & Roles
* **Warm Charcoal Canvas (`#141218`)**: Primary scaffold and app background.
* **Tonal Surface (`#1D1B20`)**: Bottom navigation bar, modal sheets, and base card surfaces.
* **Elevated Container (`#26232B`)**: Filled input fields, filter chips, and nested exercise cards.
* **Highest Surface Container (`#2F2B35`)**: Interactive set rows and focused input pills.
* **Soft Lavender Primary (`#D0BCFF`)**: Primary buttons, active tab highlights, and key workout metrics (`onPrimary`: `#381E72`).
* **Muted Plum Container (`#4F378B`)**: Tonal action buttons, active navigation pills, and primary badges (`onPrimaryContainer`: `#EADDFF`).
* **Lilac Grey Secondary (`#CCC2DC`)**: Secondary badges, rest timer progress, and subtle chart accents (`secondaryContainer`: `#4A4458`).
* **Dusty Rose Tertiary (`#EFB8C8`)**: PR highlights and milestone accents.
* **Crisp Alabaster Text (`#E6E0E9`)**: Primary headings and exercise titles.
* **Muted Ash Text (`#CAC4D0`)**: Secondary metadata, set prescriptions, and hints.
* **Subtle Divider Outline (`#49454F`)**: Hairline 1dp borders on outlined chips and resting cards.

## 3. Typography Rules
Clean sans-serif hierarchy (`Roboto Flex` / `Inter`) with strong weight contrast between screen titles (`24sp`–`26sp` SemiBold) and compact metadata (`12sp` Medium). All numeric timers, weights, reps, and volume counters use tabular figures (`tnum`) to prevent layout jitter.

## 4. Component Stylings
* **Buttons:** Pill-shaped tonal containers (`#4F378B` / `#D0BCFF`) with generous horizontal padding and compact icons.
* **Cards/Containers:** Softly rounded rectangles (`16dp` corner radius) using tonal surface stepping (`#1D1B20` on `#141218`) with minimal or hairline (`#49454F`) borders and zero heavy shadows.
* **Inputs/Forms:** Filled rectangular boxes (`#26232B`) with top-aligned labels and subtle rounded corners (`12dp`), matching native Material 3 filled fields.
* **Filter Chips & Navigation:** Compact outlined pill chips (`8dp`–`999dp` radius) in horizontal scroll rows; Material 3 `NavigationBar` with pill active indicator.

## 5. Layout Principles
Generous `16dp` outer screen margins, `12dp` vertical card rhythm, clean single-row headers with right-aligned icon actions, and bottom sheets for secondary configuration and inspection flows.

## 6. Active workout controls

The session header keeps the interval timer, rest timer and Finish action within reach while logging. Each exercise card groups its set rows under a shared weight, reps and RPE header. Superset selection and plate calculations belong to the exercise. Add Set and Add Drop Set sit below its rows. The plate calculator and warm-up generator share a sheet so the lifter can reuse the target weight and bar selection.
