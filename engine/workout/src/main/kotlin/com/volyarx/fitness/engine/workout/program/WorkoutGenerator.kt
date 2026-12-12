package com.volyarx.fitness.engine.workout.program

import com.volyarx.fitness.core.model.Difficulty
import com.volyarx.fitness.core.model.Exercise
import com.volyarx.fitness.core.model.ExerciseFamily
import com.volyarx.fitness.core.model.ExerciseLibrary
import com.volyarx.fitness.core.model.FitnessLevel
import com.volyarx.fitness.core.model.MovementPattern
import com.volyarx.fitness.core.model.TrainingGoal
import com.volyarx.fitness.core.model.UserProfile
import com.volyarx.fitness.engine.workout.WorkoutItem
import com.volyarx.fitness.engine.workout.WorkoutPlan
import com.volyarx.fitness.engine.workout.WorkoutProtocol
import kotlin.random.Random

/** Summary of recent training used by the generator. All data is local. */
data class TrainingHistory(
    val completedSessions: Int = 0,
    val sessionsLast7Days: Int = 0,
    /** Session RPE (1..10) of the last completed workouts, most recent first. */
    val recentRpe: List<Int> = emptyList(),
    val recentExerciseIds: Set<String> = emptySet(),
)

/** Explains every adjustment the generator made, so the UI can show it honestly. */
data class GeneratedWorkout(val plan: WorkoutPlan, val notes: List<GeneratorNote>)

enum class GeneratorNote { DELOAD_HIGH_RPE, PROGRESSION_LOW_RPE, DELOAD_HIGH_FREQUENCY, AGE_CONSERVATIVE, BALLISTICS_LOCKED, RESTRICTIONS_APPLIED, LIMITED_POOL }

/**
 * Local, rule-based workout generator (no AI services). Guarantees:
 *  - only animation-READY exercises are used;
 *  - contraindicated exercises for declared restrictions are excluded;
 *  - beginners get no ballistic drills until they completed [BALLISTIC_UNLOCK_SESSIONS] sessions,
 *    and never ADVANCED difficulty;
 *  - movement patterns are balanced (hinge / squat-lunge / push / pull / core-carry);
 *  - unilateral drills are planned for both sides;
 *  - load and volume are conservative and adapt to recent RPE.
 * It gives no medical advice and no result guarantees.
 */
object WorkoutGenerator {
    const val BALLISTIC_UNLOCK_SESSIONS = 6
    val DURATIONS = listOf(5, 10, 15, 20, 30, 45, 60)

    private enum class Slot(val patterns: Set<MovementPattern>) {
        HINGE(setOf(MovementPattern.HINGE)),
        SQUAT(setOf(MovementPattern.SQUAT, MovementPattern.LUNGE)),
        PUSH(setOf(MovementPattern.PUSH_VERTICAL, MovementPattern.PUSH_HORIZONTAL)),
        PULL(setOf(MovementPattern.PULL_HORIZONTAL, MovementPattern.PULL_VERTICAL)),
        CORE(setOf(MovementPattern.ROTATION, MovementPattern.LATERAL_FLEXION, MovementPattern.CORE_FLEXION, MovementPattern.ANTI_ROTATION, MovementPattern.CARRY)),
        COMPLEX(setOf(MovementPattern.COMPLEX)),
    }

    fun eligible(lib: ExerciseLibrary, profile: UserProfile, history: TrainingHistory): List<Exercise> {
        val maxDifficulty = when (profile.level) {
            FitnessLevel.BEGINNER -> Difficulty.BEGINNER
            FitnessLevel.INTERMEDIATE -> Difficulty.INTERMEDIATE
            FitnessLevel.ADVANCED -> Difficulty.ADVANCED
        }
        val ballisticsAllowed = profile.level != FitnessLevel.BEGINNER || history.completedSessions >= BALLISTIC_UNLOCK_SESSIONS
        val maxBells = if (profile.pairAvailable) 2 else 1
        return lib.workoutReady.filter { e ->
            e.exerciseFamily !in setOf(ExerciseFamily.WARM_UP, ExerciseFamily.COOL_DOWN) &&
                e.difficulty.level <= maxDifficulty.level &&
                (ballisticsAllowed || !e.ballistic) &&
                e.equipmentCount <= maxBells &&
                e.contraindications.none { it in profile.restrictions }
        }
    }

    fun generate(lib: ExerciseLibrary, profile: UserProfile, minutes: Int, history: TrainingHistory = TrainingHistory(), seed: Long = 0L): GeneratedWorkout {
        require(minutes in 5..60) { "duration must be 5..60 min" }
        val notes = mutableListOf<GeneratorNote>()
        val rnd = Random(seed)
        val pool = eligible(lib, profile, history)
        if (profile.level == FitnessLevel.BEGINNER && history.completedSessions < BALLISTIC_UNLOCK_SESSIONS) notes += GeneratorNote.BALLISTICS_LOCKED
        if (profile.restrictions.isNotEmpty()) notes += GeneratorNote.RESTRICTIONS_APPLIED

        val goal = if (profile.goal == TrainingGoal.MOBILITY) TrainingGoal.MOBILITY else profile.goal
        val slots = when (goal) {
            TrainingGoal.STRENGTH -> listOf(Slot.SQUAT, Slot.PUSH, Slot.HINGE, Slot.PULL)
            TrainingGoal.FAT_LOSS -> listOf(Slot.HINGE, Slot.SQUAT, Slot.PUSH, Slot.PULL, Slot.CORE, Slot.COMPLEX)
            TrainingGoal.ENDURANCE -> listOf(Slot.HINGE, Slot.SQUAT, Slot.PULL, Slot.CORE, Slot.PUSH)
            TrainingGoal.MUSCLE_GAIN -> listOf(Slot.SQUAT, Slot.PUSH, Slot.HINGE, Slot.PULL, Slot.CORE)
            TrainingGoal.GENERAL_FITNESS -> listOf(Slot.HINGE, Slot.SQUAT, Slot.PUSH, Slot.PULL, Slot.CORE)
            TrainingGoal.MOBILITY -> emptyList()
        }.let { if (minutes <= 10) it.take(3) else it }

        val chosen = mutableListOf<Exercise>()
        if (goal == TrainingGoal.MOBILITY) {
            chosen += listOfNotNull(lib["bw_arm_sweeps"], lib["bw_hip_hinge"], lib["bw_squat"], lib["bw_forward_fold"])
            pool.firstOrNull { it.id == "kb_goblet_squat" }?.let { chosen += it }
            pool.firstOrNull { it.id == "kb_lateral_lunge" }?.let { chosen += it }
        } else {
            for (slot in slots) {
                val cands = pool.filter { it.movementPattern in slot.patterns && it !in chosen }
                if (cands.isEmpty()) continue
                // prefer exercises not done recently, then random (seeded) for variety
                val fresh = cands.filter { it.id !in history.recentExerciseIds }.ifEmpty { cands }
                chosen += fresh[rnd.nextInt(fresh.size)]
            }
        }
        if (chosen.size < 3) {
            notes += GeneratorNote.LIMITED_POOL
            pool.filter { it !in chosen }.take(3 - chosen.size).forEach { chosen += it }
        }
        // ballistic / heavy hinge first, core and carries last (fatigue management)
        val ordered = chosen.sortedBy { e ->
            when {
                e.ballistic -> 0; e.movementPattern == MovementPattern.HINGE -> 1; e.movementPattern == MovementPattern.SQUAT -> 2
                e.movementPattern in Slot.PUSH.patterns || e.movementPattern in Slot.PULL.patterns -> 3; else -> 4
            }
        }

        // volume / intensity modifiers
        var volume = 1.0
        var extraRest = 0
        val lastRpe = history.recentRpe.firstOrNull()
        if (lastRpe != null && lastRpe >= 9) { volume *= 0.8; extraRest += 10; notes += GeneratorNote.DELOAD_HIGH_RPE }
        else if (history.recentRpe.size >= 2 && history.recentRpe.take(2).all { it <= 5 }) { volume *= 1.1; notes += GeneratorNote.PROGRESSION_LOW_RPE }
        if (history.sessionsLast7Days >= 5) { volume *= 0.85; notes += GeneratorNote.DELOAD_HIGH_FREQUENCY }
        if ((profile.age ?: 0) >= 60) { volume *= 0.85; extraRest += 10; notes += GeneratorNote.AGE_CONSERVATIVE }

        val beginner = profile.level == FitnessLevel.BEGINNER
        val (protocol, work, rest) = when (goal) {
            TrainingGoal.FAT_LOSS -> Triple(WorkoutProtocol.HIIT, if (beginner) 30 else 35, if (beginner) 30 else 20)
            TrainingGoal.ENDURANCE -> Triple(WorkoutProtocol.CIRCUIT, 45, 15)
            TrainingGoal.STRENGTH -> Triple(WorkoutProtocol.STRENGTH_SETS, 0, 90)
            TrainingGoal.MUSCLE_GAIN -> Triple(WorkoutProtocol.REPS, 0, 60)
            TrainingGoal.MOBILITY -> Triple(WorkoutProtocol.TIMED, 45, 15)
            TrainingGoal.GENERAL_FITNESS -> Triple(WorkoutProtocol.CIRCUIT, if (beginner) 30 else 40, if (beginner) 30 else 20)
        }
        val weights = profile.availableKettlebellsKg
        fun loadFor(e: Exercise): Load = when {
            e.equipmentCount == 0 -> Load.NONE
            e.movementPattern in setOf(MovementPattern.PUSH_VERTICAL, MovementPattern.ROTATION, MovementPattern.CORE_FLEXION) || e.unilateral && e.movementPattern != MovementPattern.HINGE -> Load.LIGHT
            e.movementPattern == MovementPattern.HINGE && !e.ballistic -> Load.HEAVY
            else -> Load.MEDIUM
        }
        val items = ordered.map { e ->
            val weight = pickWeight(weights, loadFor(e), profile.level)
            when (protocol) {
                WorkoutProtocol.STRENGTH_SETS -> WorkoutItem(e.id, weight, reps = if (beginner) 8 else 5, sets = (3 * volume).toInt().coerceIn(2, 5),
                    restBetweenSetsSeconds = 90 + extraRest, restSeconds = 60 + extraRest, unilateral = e.unilateral)
                WorkoutProtocol.REPS -> WorkoutItem(e.id, weight, reps = 10, sets = (3 * volume).toInt().coerceIn(2, 4),
                    restBetweenSetsSeconds = 60 + extraRest, restSeconds = 60 + extraRest, unilateral = e.unilateral)
                else -> WorkoutItem(e.id, weight, workSeconds = ((if (e.unilateral) work * 3 / 4 else work) * volume).toInt().coerceIn(15, 60),
                    restSeconds = rest + extraRest, unilateral = e.unilateral)
            }
        }
        val short = minutes <= 10
        val base = WorkoutPlan(
            id = "generated", name = "Generated", protocol = protocol, items = items, rounds = 1,
            roundRestSeconds = 60 + extraRest,
            warmUp = if (short) WarmUps.short else WarmUps.standard,
            coolDown = if (short) WarmUps.shortCoolDown else WarmUps.coolDown,
        )
        val uni = { id: String -> lib[id]?.unilateral == true }
        val rounds = ProgramLibrary.fitRounds(base, minutes, uni)
        return GeneratedWorkout(base.copy(rounds = rounds), notes)
    }
}
