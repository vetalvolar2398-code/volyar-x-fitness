package com.volyarx.fitness.engine.workout

import com.volyarx.fitness.core.model.ExerciseLibrary
import com.volyarx.fitness.core.model.FitnessLevel
import com.volyarx.fitness.core.model.Restriction
import com.volyarx.fitness.core.model.TrainingGoal
import com.volyarx.fitness.core.model.UserProfile
import com.volyarx.fitness.engine.workout.program.GeneratorNote
import com.volyarx.fitness.engine.workout.program.Load
import com.volyarx.fitness.engine.workout.program.ProgramLibrary
import com.volyarx.fitness.engine.workout.program.TrainingHistory
import com.volyarx.fitness.engine.workout.program.WorkoutGenerator
import com.volyarx.fitness.engine.workout.program.pickWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgramAndGeneratorTest {
    private val lib = ExerciseLibrary.loadBundled()
    private val uni = { id: String -> lib[id]?.unilateral == true }

    private fun ids(p: WorkoutPlan) = (p.items.flatMap { listOf(it.exerciseId) + it.amrapExerciseIds } + p.warmUp.map { it.exerciseId } + p.coolDown.map { it.exerciseId }).toSet()

    @Test fun atLeastTwelveProgramsAllUsingReadyExercises() {
        assertTrue(ProgramLibrary.all.size >= 12)
        for (tpl in ProgramLibrary.all) {
            val plan = ProgramLibrary.build(tpl, lib, listOf(8, 12, 16, 24), FitnessLevel.INTERMEDIATE, tpl.defaultMinutes)
            for (id in ids(plan)) assertTrue("${tpl.id} uses $id", lib[id]?.isWorkoutReady == true)
            val t = TimelineCompiler.compile(plan, uni)
            assertTrue(tpl.id, t.isNotEmpty())
        }
    }

    @Test fun programDurationFitsRequestedMinutes() {
        for (tpl in ProgramLibrary.all.filter { it.fixedRounds == null }) for (min in listOf(15, 20, 30)) {
            val plan = ProgramLibrary.build(tpl, lib, listOf(16), FitnessLevel.BEGINNER, min)
            val ms = TimelineCompiler.estimateDurationMs(TimelineCompiler.compile(plan, uni))
            if (plan.rounds > 1) assertTrue("${tpl.id} $min min -> ${ms / 60000.0}", ms <= min * 60_000L)
        }
    }

    @Test fun weightPicking() {
        assertEquals(8, pickWeight(listOf(16, 8, 12), Load.MEDIUM, FitnessLevel.BEGINNER))
        assertEquals(12, pickWeight(listOf(16, 8, 12), Load.HEAVY, FitnessLevel.BEGINNER))
        assertEquals(16, pickWeight(listOf(16, 8, 12), Load.HEAVY, FitnessLevel.ADVANCED))
        assertEquals(null, pickWeight(emptyList(), Load.MEDIUM, FitnessLevel.BEGINNER))
    }

    @Test fun beginnersGetNoBallisticsAndNoAdvanced() {
        val p = UserProfile(level = FitnessLevel.BEGINNER, goal = TrainingGoal.FAT_LOSS)
        for (seed in 0L..30L) for (min in WorkoutGenerator.DURATIONS) {
            val g = WorkoutGenerator.generate(lib, p, min, TrainingHistory(completedSessions = 0), seed)
            for (item in g.plan.items) {
                val e = lib.require(item.exerciseId)
                assertTrue("${e.id} ballistic for beginner", !e.ballistic)
                assertTrue(e.difficulty.level == 1)
            }
            assertTrue(GeneratorNote.BALLISTICS_LOCKED in g.notes)
        }
    }

    @Test fun restrictionsAreRespected() {
        val p = UserProfile(level = FitnessLevel.ADVANCED, goal = TrainingGoal.GENERAL_FITNESS, restrictions = setOf(Restriction.LOWER_BACK, Restriction.SHOULDERS), pairAvailable = true)
        for (seed in 0L..30L) {
            val g = WorkoutGenerator.generate(lib, p, 30, seed = seed)
            for (item in g.plan.items) assertTrue(item.exerciseId, lib.require(item.exerciseId).contraindications.none { it in p.restrictions })
        }
    }

    @Test fun generatedPlansAreBalancedAndFitDuration() {
        val p = UserProfile(level = FitnessLevel.INTERMEDIATE, goal = TrainingGoal.GENERAL_FITNESS, availableKettlebellsKg = listOf(12, 16, 20))
        for (min in WorkoutGenerator.DURATIONS) {
            val g = WorkoutGenerator.generate(lib, p, min, seed = min.toLong())
            assertTrue(g.plan.items.size >= 3)
            assertTrue(g.plan.items.all { lib.require(it.exerciseId).isWorkoutReady })
            val patterns = g.plan.items.map { lib.require(it.exerciseId).movementPattern }.toSet()
            assertTrue("$min: $patterns", patterns.size >= 3)
            val ms = TimelineCompiler.estimateDurationMs(TimelineCompiler.compile(g.plan, uni))
            if (g.plan.rounds > 1) assertTrue("$min min -> ${ms / 60000.0}", ms <= min * 60_000L)
        }
    }

    @Test fun highRpeDeloads() {
        val p = UserProfile(level = FitnessLevel.INTERMEDIATE, goal = TrainingGoal.FAT_LOSS)
        val normal = WorkoutGenerator.generate(lib, p, 20, TrainingHistory(completedSessions = 10), seed = 1)
        val tired = WorkoutGenerator.generate(lib, p, 20, TrainingHistory(completedSessions = 10, recentRpe = listOf(10)), seed = 1)
        assertTrue(GeneratorNote.DELOAD_HIGH_RPE in tired.notes)
        assertTrue(tired.plan.items.first().workSeconds!! < normal.plan.items.first().workSeconds!!)
    }
}
