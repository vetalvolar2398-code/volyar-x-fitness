package com.volyarx.fitness.engine.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeClock(var now: Long = 1_000_000L) : MonotonicClock {
    override fun nowMs() = now
    fun advance(ms: Long) { now += ms }
}

class WorkoutEngineTest {

    private fun timedPlan(rounds: Int = 2) = WorkoutPlan(
        id = "t", name = "Timed", protocol = WorkoutProtocol.CIRCUIT,
        items = listOf(
            WorkoutItem("swing", weightKg = 16, workSeconds = 30, restSeconds = 15),
            WorkoutItem("row", weightKg = 16, workSeconds = 20, restSeconds = 15, unilateral = true),
        ),
        rounds = rounds, roundRestSeconds = 60, preparationSeconds = 10,
        warmUp = listOf(WorkoutItem("halo", workSeconds = 30)),
        coolDown = listOf(WorkoutItem("stretch", workSeconds = 30)),
    )

    @Test fun compilesSidesRestsAndRoundRest() {
        val t = TimelineCompiler.compile(timedPlan())
        val kinds = t.map { it.kind }
        assertEquals(SegmentKind.PREPARATION, kinds.first())
        assertEquals(SegmentKind.COOL_DOWN, kinds.last())
        assertEquals(2, kinds.count { it == SegmentKind.SIDE_SWITCH })
        assertEquals(1, kinds.count { it == SegmentKind.ROUND_REST })
        assertEquals(6, t.count { it.kind == SegmentKind.ACTIVE })
        // countdown inserted after warm-up (no built-in countdown there)
        assertEquals(SegmentKind.COUNTDOWN, t[2].kind)
        assertEquals(t.indices.toList(), t.map { it.index })
        // rest shows the upcoming exercise
        assertEquals("row", t.first { it.kind == SegmentKind.REST }.exerciseId)
    }

    @Test fun runsToCompletionWithExactTotalDuration() {
        val t = TimelineCompiler.compile(timedPlan())
        val clock = FakeClock()
        val e = WorkoutEngine(t, clock)
        val start = clock.now
        e.start()
        var lastState = e.currentState
        val total = t.sumOf { it.durationMs!! }
        // irregular ticking, 37 ms .. 400 ms
        var step = 37L
        while (!e.currentState.isFinished) {
            clock.advance(step); step = (step * 7 + 13) % 400 + 37
            e.tick(); lastState = e.currentState
            if (clock.now - start > total + 10_000) break
        }
        assertEquals(WorkoutState.COMPLETED, lastState)
        // completion happens at the first tick after the exact planned end
        assertTrue(clock.now - start >= total)
        assertTrue(clock.now - start < total + 440)
        val active = e.snapshot().logs
        assertEquals(6, active.size)
        assertTrue(active.all { !it.skipped && it.confirmedReps == null })
    }

    @Test fun noDriftOverLongSession() {
        val items = (1..50).map { WorkoutItem("ex$it", workSeconds = 7, restSeconds = 3) }
        val plan = WorkoutPlan("d", "drift", WorkoutProtocol.HIIT, items, rounds = 10, preparationSeconds = 0)
        val t = TimelineCompiler.compile(plan)
        val clock = FakeClock()
        val e = WorkoutEngine(t, clock)
        e.start()
        val total = t.sumOf { it.durationMs!! }
        // tick at 333 ms (not a divisor of segment lengths)
        var ticks = 0
        while (!e.currentState.isFinished) { clock.advance(333); e.tick(); ticks++ }
        val elapsed = ticks * 333L
        assertTrue("elapsed=$elapsed total=$total", elapsed - total in 0..333)
    }

    @Test fun pauseExcludesTimeAndResumeContinues() {
        val t = TimelineCompiler.compile(timedPlan())
        val clock = FakeClock()
        val e = WorkoutEngine(t, clock)
        e.start()
        clock.advance(4_000); e.tick()
        e.pause()
        assertEquals(WorkoutState.PAUSED, e.currentState)
        assertEquals(WorkoutState.PREPARATION, e.snapshot().pausedFrom)
        clock.advance(600_000); e.tick()
        assertEquals(WorkoutState.PAUSED, e.currentState)
        assertEquals(6_000L, e.snapshot().remainingMs)
        e.resume()
        assertEquals(WorkoutState.PREPARATION, e.currentState)
        clock.advance(6_000); e.tick()
        assertEquals(WorkoutState.WARM_UP, e.currentState)
    }

    @Test fun skipLogsSkippedAndAdvances() {
        val plan = WorkoutPlan("s", "s", WorkoutProtocol.TIMED, listOf(WorkoutItem("a", workSeconds = 30, restSeconds = 10), WorkoutItem("b", workSeconds = 30)), preparationSeconds = 0)
        val clock = FakeClock()
        val e = WorkoutEngine(TimelineCompiler.compile(plan), clock)
        e.start()
        assertEquals(WorkoutState.ACTIVE_EXERCISE, e.currentState)
        clock.advance(5_000); e.skip()
        assertEquals(WorkoutState.REST, e.currentState)
        assertTrue(e.snapshot().logs.single().skipped)
        e.skip(); assertEquals(WorkoutState.ACTIVE_EXERCISE, e.currentState)
        assertEquals("b", e.snapshot().segment!!.exerciseId)
        e.skip(); assertEquals(WorkoutState.COMPLETED, e.currentState)
    }

    @Test fun skipWhilePausedStaysPausedOnNextSegment() {
        val plan = WorkoutPlan("s", "s", WorkoutProtocol.TIMED, listOf(WorkoutItem("a", workSeconds = 30, restSeconds = 10), WorkoutItem("b", workSeconds = 30)), preparationSeconds = 0)
        val clock = FakeClock()
        val e = WorkoutEngine(TimelineCompiler.compile(plan), clock)
        e.start(); clock.advance(3_000); e.pause(); clock.advance(50_000)
        e.skip()
        assertEquals(WorkoutState.PAUSED, e.currentState)
        assertEquals(10_000L, e.snapshot().remainingMs)
        e.resume(); assertEquals(WorkoutState.REST, e.currentState)
        clock.advance(10_000); e.tick()
        assertEquals(WorkoutState.ACTIVE_EXERCISE, e.currentState)
    }

    @Test fun restartSegmentResetsTimer() {
        val plan = WorkoutPlan("s", "s", WorkoutProtocol.TIMED, listOf(WorkoutItem("a", workSeconds = 30)), preparationSeconds = 0)
        val clock = FakeClock()
        val e = WorkoutEngine(TimelineCompiler.compile(plan), clock)
        e.start(); clock.advance(20_000); e.tick()
        e.restartSegment()
        assertEquals(30_000L, e.snapshot().remainingMs)
    }

    @Test fun openEndedSetWaitsForConfirmation() {
        val plan = WorkoutPlan("r", "reps", WorkoutProtocol.STRENGTH_SETS,
            listOf(WorkoutItem("press", reps = 5, sets = 2, restBetweenSetsSeconds = 90)), preparationSeconds = 0)
        val clock = FakeClock()
        val e = WorkoutEngine(TimelineCompiler.compile(plan), clock)
        e.start()
        clock.advance(10 * 60_000); e.tick()
        assertEquals(WorkoutState.ACTIVE_EXERCISE, e.currentState)
        assertNull(e.snapshot().remainingMs)
        e.completeSet(4)
        assertEquals(WorkoutState.REST, e.currentState)
        assertEquals(4, e.snapshot().logs.single().confirmedReps)
        clock.advance(90_000); e.tick()
        assertEquals(WorkoutState.ACTIVE_EXERCISE, e.currentState)
        e.completeSet(5)
        assertEquals(WorkoutState.COMPLETED, e.currentState)
        assertEquals(listOf(4, 5), e.snapshot().logs.map { it.confirmedReps })
    }

    @Test fun unilateralRepsProducesPerSideSets() {
        val plan = WorkoutPlan("u", "u", WorkoutProtocol.REPS, listOf(WorkoutItem("row", reps = 8, unilateral = true)), preparationSeconds = 0)
        val t = TimelineCompiler.compile(plan)
        assertEquals(listOf(SegmentKind.ACTIVE, SegmentKind.SIDE_SWITCH, SegmentKind.ACTIVE), t.map { it.kind })
        assertEquals(listOf(Side.RIGHT, Side.LEFT, Side.LEFT), t.map { it.side })
        val clock = FakeClock()
        val e = WorkoutEngine(t, clock)
        e.start(); e.completeSet(8)
        assertEquals(WorkoutState.SIDE_SWITCH, e.currentState)
        clock.advance(5_000); e.tick()
        assertEquals(WorkoutState.ACTIVE_EXERCISE, e.currentState)
        assertEquals(Side.LEFT, e.snapshot().segment!!.side)
    }

    @Test fun emomWindowTurnsRemainderIntoRest() {
        val plan = WorkoutPlan("e", "emom", WorkoutProtocol.EMOM, listOf(WorkoutItem("swing", reps = 10, sets = 3, emom = true)), preparationSeconds = 0)
        val clock = FakeClock()
        val e = WorkoutEngine(TimelineCompiler.compile(plan), clock)
        e.start()
        clock.advance(25_000); e.tick(); e.completeSet(10)
        assertEquals(WorkoutState.REST, e.currentState)
        assertTrue(e.snapshot().emomResting)
        assertEquals(35_000L, e.snapshot().remainingMs)
        clock.advance(35_000); e.tick()
        assertEquals(WorkoutState.ACTIVE_EXERCISE, e.currentState)
        assertEquals(2, e.snapshot().segment!!.setIndex)
        assertFalse(e.snapshot().emomResting)
        // window not confirmed: logged with null reps when the minute ends
        clock.advance(60_000); e.tick()
        assertEquals(2, e.snapshot().logs.size)
        assertNull(e.snapshot().logs[1].confirmedReps)
    }

    @Test fun amrapCountsRounds() {
        val plan = WorkoutPlan("a", "amrap", WorkoutProtocol.AMRAP,
            listOf(WorkoutItem("amrap", workSeconds = 300, amrapExerciseIds = listOf("swing", "squat"), amrapReps = listOf(10, 10))), preparationSeconds = 0)
        val clock = FakeClock()
        val e = WorkoutEngine(TimelineCompiler.compile(plan), clock)
        e.start()
        assertEquals("swing", e.snapshot().currentExerciseId)
        e.advanceAmrap(); assertEquals("squat", e.snapshot().currentExerciseId)
        e.advanceAmrap(); assertEquals(1, e.snapshot().amrapRounds)
        e.advanceAmrap()
        clock.advance(300_000); e.tick()
        assertEquals(WorkoutState.COMPLETED, e.currentState)
        assertEquals(1, e.snapshot().logs.single().confirmedReps)
    }

    @Test fun tabataShape() {
        val plan = WorkoutPlan("tb", "tabata", WorkoutProtocol.TABATA,
            listOf(WorkoutItem("swing", workSeconds = 20, sets = 8, restBetweenSetsSeconds = 10, restSeconds = 60),
                WorkoutItem("squat", workSeconds = 20, sets = 8, restBetweenSetsSeconds = 10)), preparationSeconds = 10)
        val t = TimelineCompiler.compile(plan)
        assertEquals(16, t.count { it.kind == SegmentKind.ACTIVE })
        assertEquals(10_000L + 2 * (8 * 20_000L + 7 * 10_000L) + 60_000L, t.sumOf { it.durationMs!! })
    }

    @Test fun countdownCuesAreNotBurstAfterFreeze() {
        val plan = WorkoutPlan("c", "c", WorkoutProtocol.TIMED, listOf(WorkoutItem("a", workSeconds = 30), WorkoutItem("b", workSeconds = 30)), preparationSeconds = 0)
        val clock = FakeClock()
        val e = WorkoutEngine(TimelineCompiler.compile(plan), clock)
        e.start(); e.tick()
        clock.advance(28_500)
        val cues = e.tick()
        assertEquals(1, cues.filterIsInstance<Cue.Countdown>().size)
        assertEquals(2, cues.filterIsInstance<Cue.Countdown>().single().secondsLeft)
        clock.advance(1_000); assertEquals(1, e.tick().filterIsInstance<Cue.Countdown>().single().secondsLeft)
        clock.advance(100); assertTrue(e.tick().none { it is Cue.Countdown })
    }

    @Test fun checkpointRestoreResumesPaused() {
        val t = TimelineCompiler.compile(timedPlan())
        val clock = FakeClock()
        val e = WorkoutEngine(t, clock)
        e.start()
        clock.advance(10_000 + 30_000 + 3_000 + 12_000); e.tick()
        val cp = e.checkpoint()
        val e2 = WorkoutEngine(t, FakeClock(5L))
        e2.restore(cp)
        assertEquals(WorkoutState.PAUSED, e2.currentState)
        assertEquals(cp.segmentIndex, e2.snapshot().segmentIndex)
        assertEquals(18_000L, e2.snapshot().remainingMs)
        e2.resume()
        assertEquals(WorkoutState.ACTIVE_EXERCISE, e2.currentState)
    }

    @Test fun stopCancels() {
        val clock = FakeClock()
        val e = WorkoutEngine(TimelineCompiler.compile(timedPlan()), clock)
        e.start(); e.stop()
        assertEquals(WorkoutState.CANCELLED, e.currentState)
        assertTrue(e.tick().contains(Cue.Cancelled))
        clock.advance(60_000)
        assertTrue(e.tick().isEmpty())
    }
}
