# Test report — 1.0.0-rc1 (commit aac1b01)

Command: `./gradlew test :app:lintDebug :app:assembleDebug :app:assembleRelease` — **PASS**

| Module | Suite | Tests | Result | What is covered |
|---|---|---|---|---|
| core:model | CatalogTest | 6 | PASS | catalog size 100–150, unique ids/slugs, references, completeness, status consistency, localization fallback |
| engine:workout | WorkoutEngineTest | 15 | PASS | compile, full run with irregular ticks, no drift, pause, skip (also while paused), restart, open sets, unilateral, EMOM, AMRAP, Tabata, cue freeze, checkpoint/restore, stop |
| engine:workout | ProgramAndGeneratorTest | 7 | PASS | all programs use READY exercises, durations fit, weight picking, beginners get no ballistics/advanced, restrictions respected, pattern balance, RPE deload |
| engine:trainer | MotionLibraryTest | 6 | PASS | every motion and its mirror pass the biomechanical validator; 8 & 24 kg; loop seamless; validator detects a broken motion |
| engine:trainer | CatalogMotionTest | 2 | PASS | READY exercises reference valid motions, unilateral flags match, every motion used |
| engine:trainer | diagnostics (3) | 3 | PASS | report / pose search / contact-sheet tools (no-op unless enabled) |
| data | DataLayerTest | 5 | PASS | Room sessions+sets+cascade, history for generator, statistics (streak, week, charts), custom workouts, favorites, DataStore profile/settings/checkpoint |
| app | AppLogicTest | 4 | PASS | builder → plans for every protocol, library filters, voice phrases RU/EN/IT incl. plurals, clock format |
| app | ScreensTest | 15 | PASS | renders all screens (RU, EN, IT, landscape); full flow: start → skip → confirm reps → pause → stop → summary → save to DB |
| **Total** | | **63** | **PASS** | |

Lint: 0 errors, 8 warnings. Release APK: R8 verified to keep serializers, Room implementation and the catalog resource; `apksigner verify` PASS.

## Not covered (honest gaps)
* No instrumented tests on an emulator or device (the cloud environment has no KVM). Status of on-device behaviour: **NOT TESTED**.
* Screenshots in `docs/screenshots` are Robolectric JVM renders, not device captures.
* Animation correctness is checked by automated biomechanical rules only; no expert review.
