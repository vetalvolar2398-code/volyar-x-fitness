# Architecture

## Modules
| Module | Type | Responsibility |
|---|---|---|
| `:core:model` | Kotlin/JVM | Domain model (Exercise, enums, localized text, UserProfile), bundled catalog `catalog/exercises.json`, `ExerciseLibrary`. |
| `:engine:workout` | Kotlin/JVM | `WorkoutPlan` → `TimelineCompiler` → segments; `WorkoutEngine` state machine; `ProgramLibrary` (13 templates); `WorkoutGenerator`. No Android dependencies. |
| `:engine:trainer` | Kotlin/JVM | Procedural 3D mannequin: `Pose`, `Skeleton` (FK + 2-bone IK for planted feet), `Motion` (Hermite keyframes, mirroring), `MotionLibrary` (36 motions), `MotionValidator`, `SceneBuilder` (3D → depth-sorted 2D primitives). |
| `:data` | Android library | Room (`workout_sessions`, `set_logs`, `custom_workouts`, `favorites`; schema exported in `data/schemas`), DataStore (profile, settings, in-flight workout checkpoint), repositories, progress statistics. |
| `:app` | Android app | Jetpack Compose + Material 3 UI, navigation, `WorkoutController`, `VoiceCoach` (Android TTS), `TrainerView` (Compose Canvas renderer). |

Dependency direction: `app → data → engine:workout → core:model`, `app → engine:trainer → core:model`.

## Patterns
* MVVM-style unidirectional data flow: repositories expose `Flow`s, composables collect with `collectAsStateWithLifecycle`; actions call repositories / `WorkoutController`.
* Manual DI: `AppContainer` (created in `VolyarApp`).
* Pure, JVM-tested domain engines; the Android layer is thin.

## Workout engine
States: `IDLE, PREPARATION, WARM_UP, COUNTDOWN, ACTIVE_EXERCISE, SIDE_SWITCH, REST, ROUND_REST, PAUSED, COOL_DOWN, COMPLETED, CANCELLED`.
The plan is compiled into a flat list of segments (timed or open-ended). Each segment start is anchored to the exact computed end of the previous
one, so tick jitter never accumulates (tested with 333 ms irregular ticks). Time comes from `SystemClock.elapsedRealtime()` (monotonic).
Cues (`SegmentStarted`, `Countdown`, `TimeLeft`, `HalfTime`, ...) are emitted once per segment; after a freeze only the latest is voiced.
Repetitions are **never detected automatically**: the user confirms them (during open sets or in the summary).

Lifecycle: `WorkoutController` lives in the application scope (survives rotation); it pauses on `ON_STOP` and on audio-focus loss
(incoming call), and writes an `EngineCheckpoint` to DataStore on every segment change and every 5 s. After process death the workout is restored **paused**.

## Virtual trainer (ADR-001)
Video/Blender pipelines and paid assets were unavailable, so the trainer is a real-time procedural mannequin:
joint-angle key poses, FK, analytic IK that keeps supporting feet planted (knees track over toes), periodic Hermite splines with holds,
mirroring for unilateral drills. Each motion is checked by `MotionValidator`: bone lengths, floor penetration, foot sliding, centre of mass
inside the support polygon (Winter segment masses; static 4 cm, ballistic 12 cm tolerance), kettlebell–body collisions, joint ranges, knee valgus,
seamless loop, bell reaching the floor where the drill requires it. Only motions with zero issues are `READY`
(`verificationStatus = AUTOMATED_CHECKS_PASSED`). `EXPERT_VERIFIED` is never set automatically.
The same `SceneBuilder` feeds the Compose renderer and an offline Java2D renderer (contact sheets for review).
Media3 is not used yet (no video assets).

## Voice coach
Android `TextToSpeech` only (no network). Language availability is checked; on missing voice the UI shows a notice and beeps are used.
New-segment phrases flush the queue, minor cues are dropped while speaking (no overlap); transient audio focus with ducking.

## Generator rules
Only `READY` exercises; contraindications for declared restrictions excluded; beginners: no ballistics until 6 completed sessions, no advanced drills;
pattern slots by goal (hinge/squat/push/pull/core), heavy/ballistic first; protocol by goal; weights picked from the user's bells;
volume −20 % after RPE ≥ 9, +10 % after two easy sessions, −15 % at ≥ 5 sessions/week, −15 % and more rest at age ≥ 60; deterministic seed.
