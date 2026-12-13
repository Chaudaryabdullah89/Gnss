# SurveyX GNSS 3.0 (native)

The rebuild of SurveyX GNSS in Kotlin and Jetpack Compose. Plan and rules: `docs/GNSS-3-PLAN.md`.
The 2.x app (`app/`) and the earlier `v3/` alpha are untouched; 3.0 installs beside 2.x as
`com.surveyx.gnss3` until the release (R6).

## Modules
| Module | What it holds |
|---|---|
| `core-model` | Plain Kotlin: position quality in plain words, field codes |
| `designsystem` | The look: colours (light, dark), type, 56 dp touch targets and glove mode, cards, status chip, explain sheet, task cards, the main action bar, mode chips, list rows, icons |
| `data` | Room database (projects, points, codes, targets; schema in `data/schemas`), settings (DataStore), the project repository, the position source |
| `feature-home` | Home: start from the task; switch or create a project |
| `feature-survey` | Survey with its modes (Points, Long section, Cross section, Formation check), codes and Record |
| `feature-map` | The plan of points and lines, pinch and drag |
| `feature-stake` | Stake with its modes (Point, Chainage, Line, Structure) and targets |
| `feature-settings` | Settings: project, coordinate system, codes, receiver, appearance, glove mode, guided start |
| `app` | The four tabs, the guided first start, navigation, the status explanation, Hilt |

## Build and test
JDK 17+, Android SDK 35, Gradle 8.9+.
```
gradle :gnss3:core-model:test :gnss3:data:testDebugUnitTest :gnss3:app:recordRoborazziDebug :gnss3:app:assembleDebug
```
`recordRoborazziDebug` runs the app tests and writes screenshots of every screen (light, dark,
glove mode) to `app/screenshots/` without a phone. GitHub Actions (`build-gnss3.yml`) does the
same on every push and keeps the preview APK, the screenshots and the test results.

## Rules for every screen
Four tabs; start from the task; one main action at the bottom; two taps to any main action; plain
words; undo; nothing invented (no position is shown until there is one). See the plan.
