# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run Commands

```bash
# Build debug APK
./gradlew assembleDebug

# Install on connected device/emulator
./gradlew installDebug

# Run unit tests
./gradlew test

# Run lint
./gradlew lint

# Run a single test class
./gradlew test --tests "com.example.selfimprovementapp.ExampleUnitTest"
```

## API Key Setup

The USDA Food Data Central API key must be present in `local.properties` before building:

```
USDA_API_KEY=your_key_here
```

It is injected at build time via `BuildConfig.USDA_API_KEY` (see `app/build.gradle.kts`).

## Architecture

### Data Layer — `WorkoutDBHelper` (singleton)

All persistence goes through a single `SQLiteOpenHelper` singleton (`WorkoutDBHelper.getInstance(context)`). The DB is named `WorkoutPlanner.db`, currently at **version 7**. **`onUpgrade` drops most tables**, so incrementing the DB version will wipe user data.

Tables:
| Table | Purpose |
|---|---|
| `profile` | Single row (id=1): weight, height, age, activity_multiplier, manual_offset, goal |
| `nutrition_logs` | Per-entry food log with date, macros |
| `foodTemplates` | Saved food presets (name, macros per serving) |
| `templates` | Workout template names |
| `template_exercises` | Exercises linked to a template |
| `workout_logs` | Completed workout sessions |
| `exercise_data` | Per-set weight/reps linked to a workout_log |
| `step_logs` | `date TEXT PRIMARY KEY`, `total_at_end INTEGER` — stores **daily relative steps** (not cumulative sensor total) |

### Step Counting

`StepCounterService` runs as a foreground health service. The `TYPE_STEP_COUNTER` sensor gives a cumulative count since last reboot. The service stores `stepsAtStartOfDay` (the sensor value at day start) in `SharedPreferences("StepPrefs")` and saves `sensorTotal - stepsAtStartOfDay` as today's steps into `step_logs.total_at_end`. The column name is misleading — it holds the **relative daily count**, not the raw sensor total.

### Nutrition API

`NutritionActivity` calls the USDA FoodData Central API via Retrofit (`RetrofitClient` → `NutritionApi`). The search query string is parsed for a gram amount (e.g. `"200g chicken"`) via `extractGrams()`, then USDA's per-100g values are scaled by `grams / 100.0`.

USDA nutrient IDs used: calories (1008/208), protein (1003/203), carbs (1005/205), fat (1004/204).

### Calorie Target Calculation

`WorkoutDBHelper.getDailyCalorieTarget(steps)` computes:
`floor(BMR × activity_multiplier) + manual_offset + goalAdjustment + stepBonus`

- BMR: Mifflin-St Jeor (male formula)
- goalAdjustment: bulk +400, cutting −500, maintenance 0
- stepBonus: `steps × 0.04` kcal

### Activity Flow

```
MainActivity (dashboard)
├── NutritionActivity → SaveFoodTemplate
├── ActivityWorkout → CreateTemplateActivity
│                  → ActivityDoWorkout
├── ActivityHistory
└── SettingsActivity
```

`MainActivity.onResume()` refreshes all dashboard data from DB. There is no ViewModel or LiveData — activities call the DB directly.

### UI Theme

The app uses a cyberpunk aesthetic:
- Colors defined in `res/values/colors.xml`: `cp_neon_cyan` (#00F0FF), `cp_neon_yellow` (#F3E600), `cp_neon_pink` (#FF003F), `cp_gray_dark` (#1A1A1A), `cp_black` (#0D0D0D)
- Font: `@font/orbitron_bold` for headers, `monospace` for data/terminal text
- Cards use `com.google.android.material.card.MaterialCardView` with `app:strokeColor` and `app:strokeWidth="1dp"` for neon border effect
- Background: `@drawable/background_grid` + `@drawable/scanline_pattern` overlay (alpha 0.45)
- All buttons and cards use `cornerRadius="0dp"` (sharp, no rounding)
- Progress bars: `progress_yellow.xml` (kcal), `custom_progress_cyan.xml` (steps), `progress_pink.xml` (protein)
