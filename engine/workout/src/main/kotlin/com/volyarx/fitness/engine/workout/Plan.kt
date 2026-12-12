package com.volyarx.fitness.engine.workout

import kotlinx.serialization.Serializable

@Serializable
enum class WorkoutProtocol { TIMED, REPS, CIRCUIT, HIIT, TABATA, EMOM, AMRAP, STRENGTH_SETS, CUSTOM }

@Serializable
enum class Side { NONE, RIGHT, LEFT }

/**
 * One exercise entry of a workout plan.
 * Exactly one of [reps] / [workSeconds] drives the active phase:
 *  - workSeconds != null -> timed interval (per side for unilateral exercises)
 *  - otherwise -> open-ended set, finished when the user confirms (reps are confirmed manually).
 * [emom] turns each set into a 60 s window (work + remaining time as rest).
 * [amrapExerciseIds] + [workSeconds] describe an AMRAP block cycling through several exercises.
 */
@Serializable
data class WorkoutItem(
    val exerciseId: String,
    val weightKg: Int? = null,
    val reps: Int? = null,
    val workSeconds: Int? = null,
    val sets: Int = 1,
    val restBetweenSetsSeconds: Int = 0,
    val restSeconds: Int = 0,
    val unilateral: Boolean = false,
    val emom: Boolean = false,
    val amrapExerciseIds: List<String> = emptyList(),
    val amrapReps: List<Int> = emptyList(),
) {
    init {
        require(sets >= 1) { "sets must be >= 1" }
        require(workSeconds == null || workSeconds > 0) { "workSeconds must be > 0" }
        require(reps == null || reps > 0) { "reps must be > 0" }
        require(restSeconds >= 0 && restBetweenSetsSeconds >= 0)
        require(amrapExerciseIds.isEmpty() || workSeconds != null) { "AMRAP block needs a duration" }
    }
}

@Serializable
data class WorkoutPlan(
    val id: String,
    val name: String,
    val protocol: WorkoutProtocol,
    val items: List<WorkoutItem>,
    val rounds: Int = 1,
    val roundRestSeconds: Int = 0,
    val warmUp: List<WorkoutItem> = emptyList(),
    val coolDown: List<WorkoutItem> = emptyList(),
    val preparationSeconds: Int = 10,
    val countdownSeconds: Int = 3,
    val sideSwitchSeconds: Int = 5,
) {
    init {
        require(rounds >= 1) { "rounds must be >= 1" }
        require(items.isNotEmpty()) { "plan needs at least one item" }
    }
}
