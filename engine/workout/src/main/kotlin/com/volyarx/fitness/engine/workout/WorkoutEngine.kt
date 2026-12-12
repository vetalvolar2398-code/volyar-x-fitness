package com.volyarx.fitness.engine.workout

import kotlinx.serialization.Serializable

enum class WorkoutState {
    IDLE, PREPARATION, WARM_UP, COUNTDOWN, ACTIVE_EXERCISE, SIDE_SWITCH, REST, ROUND_REST,
    PAUSED, COOL_DOWN, COMPLETED, CANCELLED;

    val isRunning: Boolean get() = this !in setOf(IDLE, PAUSED, COMPLETED, CANCELLED)
    val isFinished: Boolean get() = this == COMPLETED || this == CANCELLED
}

/** Monotonic time source in milliseconds. Must never go backwards and must ignore wall-clock changes. */
fun interface MonotonicClock { fun nowMs(): Long }

/** Events for the voice coach / haptics / visuals. Emitted at most once per segment and key. */
sealed interface Cue {
    data class SegmentStarted(val segment: Segment, val next: Segment?) : Cue
    data class Countdown(val secondsLeft: Int, val segment: Segment) : Cue
    data class TimeLeft(val seconds: Int, val segment: Segment) : Cue
    data class HalfTime(val segment: Segment) : Cue
    data object Paused : Cue
    data object Resumed : Cue
    data object Completed : Cue
    data object Cancelled : Cue
}

@Serializable
data class SetLog(
    val segmentIndex: Int,
    val exerciseId: String,
    val round: Int,
    val setIndex: Int,
    val side: Side,
    val weightKg: Int?,
    val targetReps: Int?,
    /** Reps explicitly confirmed by the user; null = not confirmed (never estimated). */
    val confirmedReps: Int?,
    val workMs: Long,
    val skipped: Boolean,
)

/** Serializable progress data used to restore a session after process death (restored as PAUSED). */
@Serializable
data class EngineCheckpoint(
    val segmentIndex: Int,
    val elapsedInSegmentMs: Long,
    val emomResting: Boolean,
    val emomWorkMs: Long,
    val amrapPosition: Int,
    val amrapRounds: Int,
    val activeElapsedMs: Long,
    val logs: List<SetLog>,
    val finishedState: WorkoutState? = null,
)

data class WorkoutSnapshot(
    val state: WorkoutState,
    val pausedFrom: WorkoutState?,
    val segment: Segment?,
    val nextWorkSegment: Segment?,
    val segmentIndex: Int,
    val segmentCount: Int,
    val elapsedInSegmentMs: Long,
    /** Remaining time of the current timed segment; null for open-ended sets. */
    val remainingMs: Long?,
    val activeElapsedMs: Long,
    val progress: Float,
    val emomResting: Boolean,
    val amrapPosition: Int,
    val amrapRounds: Int,
    val logs: List<SetLog>,
) {
    val currentExerciseId: String?
        get() = segment?.let { s ->
            if (s.amrapExerciseIds.isNotEmpty()) s.amrapExerciseIds[amrapPosition % s.amrapExerciseIds.size] else s.exerciseId
        }
}

/**
 * Deterministic workout state machine.
 *
 * Timing: every segment's start is anchored to the exact computed end of the previous segment
 * (start_{n+1} = start_n + paused_n + duration_n), so no rounding error accumulates regardless of
 * tick frequency. All time comes from an injected [MonotonicClock].
 * The engine is not thread-safe; drive it from one thread (the UI/main dispatcher).
 */
class WorkoutEngine(
    val segments: List<Segment>,
    private val clock: MonotonicClock,
) {
    init { require(segments.isNotEmpty()) { "empty timeline" } }

    private var state: WorkoutState = WorkoutState.IDLE
    private var pausedFrom: WorkoutState? = null
    private var index = 0
    private var segStartMs = 0L
    private var pausedAtMs = 0L
    private var pausedInSegMs = 0L
    private var emomResting = false
    private var emomWorkMs = 0L
    private var amrapPosition = 0
    private var amrapRounds = 0
    private var activeElapsedBeforeSeg = 0L
    private val logs = mutableListOf<SetLog>()
    private val emitted = HashSet<String>()
    private val pending = mutableListOf<Cue>()

    val currentState: WorkoutState get() = state

    fun start() {
        if (state != WorkoutState.IDLE) return
        enterSegment(0, clock.nowMs())
    }

    fun pause() {
        if (!state.isRunning) return
        pausedFrom = state
        pausedAtMs = clock.nowMs()
        state = WorkoutState.PAUSED
        pending += Cue.Paused
    }

    fun resume() {
        if (state != WorkoutState.PAUSED) return
        pausedInSegMs += clock.nowMs() - pausedAtMs
        state = pausedFrom ?: stateFor(segments[index])
        pausedFrom = null
        pending += Cue.Resumed
    }

    /** Skip the current segment. A skipped work set is logged as skipped. */
    fun skip() {
        if (state.isFinished || state == WorkoutState.IDLE) return
        val now = clock.nowMs()
        val seg = segments[index]
        if (seg.kind == SegmentKind.ACTIVE && !emomResting) log(seg, elapsedIn(now), confirmedReps = null, skipped = true)
        if (state == WorkoutState.PAUSED) pausedInSegMs += now - pausedAtMs
        finishSegmentAt(now)
    }

    /** Restart the current segment from zero (e.g. user wants to redo the interval). */
    fun restartSegment() {
        if (state.isFinished || state == WorkoutState.IDLE) return
        val now = clock.nowMs()
        if (state == WorkoutState.PAUSED) state = pausedFrom ?: stateFor(segments[index])
        pausedFrom = null
        enterSegment(index, now)
    }

    /** Stop the workout. Logged sets are kept for the summary. */
    fun stop() {
        if (state.isFinished) return
        state = WorkoutState.CANCELLED
        pausedFrom = null
        pending += Cue.Cancelled
    }

    /**
     * User confirms the current set. For open-ended sets this advances the workout.
     * For EMOM windows the remaining time of the minute becomes rest.
     */
    fun completeSet(confirmedReps: Int?) {
        if (!(state == WorkoutState.ACTIVE_EXERCISE)) return
        val seg = segments[index]
        if (seg.kind != SegmentKind.ACTIVE) return
        val now = clock.nowMs()
        when {
            seg.emomWindow && !emomResting -> {
                emomWorkMs = elapsedIn(now)
                log(seg, emomWorkMs, confirmedReps, skipped = false)
                emomResting = true
                state = WorkoutState.REST
            }
            seg.durationMs == null -> {
                log(seg, elapsedIn(now), confirmedReps, skipped = false)
                finishSegmentAt(now)
            }
            seg.amrapExerciseIds.isNotEmpty() -> advanceAmrap()
            else -> {
                // Timed set finished early by the user.
                log(seg, elapsedIn(now), confirmedReps, skipped = false)
                finishSegmentAt(now, alreadyLogged = true)
            }
        }
    }

    /** Move to the next exercise inside an AMRAP block. */
    fun advanceAmrap() {
        val seg = segments.getOrNull(index) ?: return
        if (seg.amrapExerciseIds.isEmpty() || state != WorkoutState.ACTIVE_EXERCISE) return
        amrapPosition++
        if (amrapPosition % seg.amrapExerciseIds.size == 0) amrapRounds++
    }

    /** Advance time. Call frequently (e.g. every 100–250 ms). Returns cues produced since last call. */
    fun tick(): List<Cue> {
        if (state.isRunning) {
            val now = clock.nowMs()
            var guard = 0
            while (state.isRunning && guard++ < segments.size + 1) {
                val seg = segments[index]
                val dur = seg.durationMs ?: break
                val end = segStartMs + pausedInSegMs + dur
                if (now < end) { emitTimeCues(seg, end - now); break }
                if (seg.kind == SegmentKind.ACTIVE && !emomResting) {
                    if (seg.amrapExerciseIds.isNotEmpty()) {
                        log(seg, dur, confirmedReps = amrapRounds, skipped = false)
                    } else {
                        log(seg, dur, confirmedReps = null, skipped = false)
                    }
                }
                finishSegmentAt(end, alreadyLogged = true)
            }
        }
        return drainCues()
    }

    fun drainCues(): List<Cue> = pending.toList().also { pending.clear() }

    fun snapshot(): WorkoutSnapshot {
        val now = clock.nowMs()
        val seg = segments.getOrNull(index)
        val elapsed = when {
            state == WorkoutState.IDLE -> 0L
            state.isFinished -> 0L
            else -> elapsedIn(now)
        }
        val remaining = seg?.durationMs?.let { (it - elapsed).coerceAtLeast(0) }
        val doneFraction = if (state == WorkoutState.COMPLETED) 1f else {
            val segFrac = if (seg?.durationMs != null && seg.durationMs > 0) (elapsed.toFloat() / seg.durationMs).coerceIn(0f, 1f) else 0f
            ((index + segFrac) / segments.size).coerceIn(0f, 1f)
        }
        return WorkoutSnapshot(
            state = state,
            pausedFrom = pausedFrom,
            segment = seg,
            nextWorkSegment = nextWork(index),
            segmentIndex = index,
            segmentCount = segments.size,
            elapsedInSegmentMs = elapsed,
            remainingMs = remaining,
            activeElapsedMs = activeElapsedBeforeSeg + if (state.isRunning || state == WorkoutState.PAUSED) elapsed else 0L,
            progress = doneFraction,
            emomResting = emomResting,
            amrapPosition = amrapPosition,
            amrapRounds = amrapRounds,
            logs = logs.toList(),
        )
    }

    fun checkpoint(): EngineCheckpoint = EngineCheckpoint(
        segmentIndex = index,
        elapsedInSegmentMs = if (state == WorkoutState.IDLE) 0 else elapsedIn(clock.nowMs()),
        emomResting = emomResting,
        emomWorkMs = emomWorkMs,
        amrapPosition = amrapPosition,
        amrapRounds = amrapRounds,
        activeElapsedMs = activeElapsedBeforeSeg,
        logs = logs.toList(),
        finishedState = state.takeIf { it.isFinished },
    )

    /** Restore after process death. The session resumes in PAUSED state so the user decides when to continue. */
    fun restore(cp: EngineCheckpoint) {
        require(cp.segmentIndex in segments.indices) { "checkpoint does not match timeline" }
        val now = clock.nowMs()
        index = cp.segmentIndex
        logs.clear(); logs += cp.logs
        emomResting = cp.emomResting
        emomWorkMs = cp.emomWorkMs
        amrapPosition = cp.amrapPosition
        amrapRounds = cp.amrapRounds
        activeElapsedBeforeSeg = cp.activeElapsedMs
        emitted.clear()
        if (cp.finishedState != null) { state = cp.finishedState; return }
        segStartMs = now - cp.elapsedInSegmentMs
        pausedInSegMs = 0
        pausedAtMs = now
        pausedFrom = if (emomResting) WorkoutState.REST else stateFor(segments[index])
        state = WorkoutState.PAUSED
    }

    // ---- internals ----

    private fun elapsedIn(now: Long): Long {
        val ref = if (state == WorkoutState.PAUSED) pausedAtMs else now
        return (ref - segStartMs - pausedInSegMs).coerceAtLeast(0)
    }

    private fun finishSegmentAt(endMs: Long, @Suppress("UNUSED_PARAMETER") alreadyLogged: Boolean = false) {
        val seg = segments[index]
        if (seg.isWork) activeElapsedBeforeSeg += (seg.durationMs?.let { minOf(it, endMs - segStartMs - pausedInSegMs) } ?: (endMs - segStartMs - pausedInSegMs)).coerceAtLeast(0)
        if (index >= segments.lastIndex) {
            state = WorkoutState.COMPLETED
            pausedFrom = null
            pending += Cue.Completed
            return
        }
        enterSegment(index + 1, endMs)
    }

    private fun enterSegment(i: Int, startMs: Long) {
        index = i
        segStartMs = startMs
        pausedInSegMs = 0
        emomResting = false
        emomWorkMs = 0
        if (segments[i].amrapExerciseIds.isEmpty()) { amrapPosition = 0; amrapRounds = 0 }
        emitted.removeAll { it.startsWith("$i:") }
        if (state == WorkoutState.PAUSED) {
            pausedAtMs = startMs
            pausedFrom = stateFor(segments[i])
        } else {
            state = stateFor(segments[i])
        }
        pending += Cue.SegmentStarted(segments[i], nextWork(i))
    }

    private fun stateFor(s: Segment): WorkoutState = when (s.kind) {
        SegmentKind.PREPARATION -> WorkoutState.PREPARATION
        SegmentKind.WARM_UP -> WorkoutState.WARM_UP
        SegmentKind.COUNTDOWN -> WorkoutState.COUNTDOWN
        SegmentKind.ACTIVE -> WorkoutState.ACTIVE_EXERCISE
        SegmentKind.SIDE_SWITCH -> WorkoutState.SIDE_SWITCH
        SegmentKind.REST -> WorkoutState.REST
        SegmentKind.ROUND_REST -> WorkoutState.ROUND_REST
        SegmentKind.COOL_DOWN -> WorkoutState.COOL_DOWN
    }

    private fun nextWork(from: Int): Segment? =
        segments.drop(from + 1).firstOrNull { it.kind == SegmentKind.ACTIVE || it.kind == SegmentKind.WARM_UP || it.kind == SegmentKind.COOL_DOWN }

    private fun emitTimeCues(seg: Segment, remainingMs: Long) {
        val dur = seg.durationMs ?: return
        val key = seg.index
        // Only the most recent threshold is spoken, so a frozen app never produces a burst of stale cues.
        val secondsLeft = ((remainingMs + 999) / 1000).toInt()
        if (secondsLeft in 1..3 && dur >= 4000) {
            once("$key:cd$secondsLeft") { pending += Cue.Countdown(secondsLeft, seg) }
            return
        }
        if (secondsLeft in 4..10 && dur >= 20_000 && seg.kind != SegmentKind.PREPARATION) {
            once("$key:t10") { if (secondsLeft >= 9) pending += Cue.TimeLeft(10, seg) }
            return
        }
        if (seg.kind == SegmentKind.ACTIVE && dur >= 40_000 && remainingMs <= dur / 2 && remainingMs > dur / 2 - 2000) {
            once("$key:half") { pending += Cue.HalfTime(seg) }
        }
    }

    private inline fun once(key: String, block: () -> Unit) { if (emitted.add(key)) block() }

    private fun log(seg: Segment, workMs: Long, confirmedReps: Int?, skipped: Boolean) {
        val exerciseId = seg.amrapExerciseIds.firstOrNull()?.let { "amrap:" + seg.amrapExerciseIds.joinToString("+") } ?: seg.exerciseId ?: return
        logs.removeAll { it.segmentIndex == seg.index }
        logs += SetLog(seg.index, exerciseId, seg.round, seg.setIndex, seg.side, seg.weightKg, seg.targetReps, confirmedReps, workMs, skipped)
    }
}
