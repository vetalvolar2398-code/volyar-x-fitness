package com.volyarx.fitness.engine.workout

enum class SegmentKind { PREPARATION, WARM_UP, COUNTDOWN, ACTIVE, SIDE_SWITCH, REST, ROUND_REST, COOL_DOWN }

/**
 * A single step of the compiled workout timeline.
 * [durationMs] == null means "open-ended": the step ends when the user confirms the set.
 */
data class Segment(
    val index: Int,
    val kind: SegmentKind,
    val durationMs: Long?,
    val exerciseId: String? = null,
    val side: Side = Side.NONE,
    val round: Int = 1,
    val totalRounds: Int = 1,
    val itemIndex: Int = -1,
    val totalItems: Int = 0,
    val setIndex: Int = 1,
    val totalSets: Int = 1,
    val targetReps: Int? = null,
    val weightKg: Int? = null,
    val emomWindow: Boolean = false,
    val amrapExerciseIds: List<String> = emptyList(),
    val amrapReps: List<Int> = emptyList(),
) {
    val isTimed: Boolean get() = durationMs != null
    val isWork: Boolean get() = kind == SegmentKind.ACTIVE || kind == SegmentKind.WARM_UP || kind == SegmentKind.COOL_DOWN
}

/** Compiles a [WorkoutPlan] of any protocol into a flat, deterministic list of segments. */
object TimelineCompiler {

    fun compile(plan: WorkoutPlan, isUnilateral: (String) -> Boolean = { false }): List<Segment> {
        val out = mutableListOf<Segment>()
        fun add(s: Segment) { out += s.copy(index = out.size) }

        val firstExercise = (plan.warmUp.firstOrNull() ?: plan.items.first()).exerciseId
        if (plan.preparationSeconds > 0) {
            add(Segment(0, SegmentKind.PREPARATION, plan.preparationSeconds * 1000L, exerciseId = firstExercise))
        }

        fun addTimedBlock(items: List<WorkoutItem>, kind: SegmentKind) {
            items.forEachIndexed { i, item ->
                val seconds = item.workSeconds ?: 30
                val sides = sidesFor(item, isUnilateral)
                sides.forEachIndexed { si, side ->
                    if (si > 0) add(Segment(0, SegmentKind.SIDE_SWITCH, plan.sideSwitchSeconds * 1000L, item.exerciseId, side,
                        itemIndex = i, totalItems = items.size))
                    add(Segment(0, kind, seconds * 1000L, item.exerciseId, side, itemIndex = i, totalItems = items.size,
                        weightKg = item.weightKg, targetReps = item.reps))
                }
            }
        }

        addTimedBlock(plan.warmUp, SegmentKind.WARM_UP)

        val rounds = plan.rounds
        for (round in 1..rounds) {
            plan.items.forEachIndexed { i, item ->
                for (set in 1..item.sets) {
                    val sides = sidesFor(item, isUnilateral)
                    sides.forEachIndexed { si, side ->
                        if (si > 0) {
                            add(Segment(0, SegmentKind.SIDE_SWITCH, plan.sideSwitchSeconds * 1000L, item.exerciseId, side,
                                round, rounds, i, plan.items.size, set, item.sets, item.reps, item.weightKg))
                        } else {
                            val prev = out.lastOrNull()?.kind
                            val needsCountdown = plan.countdownSeconds > 0 && prev != null && !item.emom &&
                                prev !in setOf(SegmentKind.REST, SegmentKind.ROUND_REST, SegmentKind.PREPARATION, SegmentKind.SIDE_SWITCH)
                            if (needsCountdown) add(Segment(0, SegmentKind.COUNTDOWN, plan.countdownSeconds * 1000L, item.exerciseId, side,
                                round, rounds, i, plan.items.size, set, item.sets, item.reps, item.weightKg))
                        }
                        val duration = when {
                            item.emom -> 60_000L
                            item.workSeconds != null -> item.workSeconds * 1000L
                            else -> null
                        }
                        add(Segment(0, SegmentKind.ACTIVE, duration, item.exerciseId, side, round, rounds, i, plan.items.size,
                            set, item.sets, item.reps, item.weightKg, emomWindow = item.emom,
                            amrapExerciseIds = item.amrapExerciseIds, amrapReps = item.amrapReps))
                    }
                    val lastSet = set == item.sets
                    val lastItem = i == plan.items.lastIndex
                    val lastRound = round == rounds
                    when {
                        !lastSet -> if (item.restBetweenSetsSeconds > 0) add(rest(SegmentKind.REST, item.restBetweenSetsSeconds, plan, i, round, rounds, nextOf(plan, i, set + 1, round)))
                        !lastItem -> if (item.restSeconds > 0) add(rest(SegmentKind.REST, item.restSeconds, plan, i, round, rounds, plan.items[i + 1].exerciseId))
                        !lastRound -> {
                            val secs = if (plan.roundRestSeconds > 0) plan.roundRestSeconds else item.restSeconds
                            if (secs > 0) add(rest(if (plan.roundRestSeconds > 0) SegmentKind.ROUND_REST else SegmentKind.REST, secs, plan, i, round, rounds, plan.items.first().exerciseId))
                        }
                    }
                }
            }
        }

        addTimedBlock(plan.coolDown, SegmentKind.COOL_DOWN)
        return out
    }

    private fun nextOf(plan: WorkoutPlan, i: Int, @Suppress("UNUSED_PARAMETER") set: Int, @Suppress("UNUSED_PARAMETER") round: Int) = plan.items[i].exerciseId

    private fun rest(kind: SegmentKind, seconds: Int, plan: WorkoutPlan, i: Int, round: Int, rounds: Int, nextExercise: String) =
        Segment(0, kind, seconds * 1000L, exerciseId = nextExercise, round = round, totalRounds = rounds, itemIndex = i, totalItems = plan.items.size)

    private fun sidesFor(item: WorkoutItem, isUnilateral: (String) -> Boolean): List<Side> =
        if (item.amrapExerciseIds.isEmpty() && (item.unilateral || isUnilateral(item.exerciseId))) listOf(Side.RIGHT, Side.LEFT) else listOf(Side.NONE)

    /** Planned duration in ms, counting open-ended sets with [openSetEstimateMs]. */
    fun estimateDurationMs(segments: List<Segment>, openSetEstimateMs: Long = 45_000L): Long =
        segments.sumOf { it.durationMs ?: openSetEstimateMs }
}
