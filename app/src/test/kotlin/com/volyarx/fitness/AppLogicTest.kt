package com.volyarx.fitness

import androidx.test.core.app.ApplicationProvider
import com.volyarx.fitness.core.model.AppLanguage
import com.volyarx.fitness.core.model.Difficulty
import com.volyarx.fitness.core.model.ExerciseLibrary
import com.volyarx.fitness.core.model.Muscle
import com.volyarx.fitness.engine.workout.Cue
import com.volyarx.fitness.engine.workout.Segment
import com.volyarx.fitness.engine.workout.SegmentKind
import com.volyarx.fitness.engine.workout.Side
import com.volyarx.fitness.engine.workout.TimelineCompiler
import com.volyarx.fitness.engine.workout.WorkoutProtocol
import com.volyarx.fitness.ui.library.LibraryFilter
import com.volyarx.fitness.ui.library.filterExercises
import com.volyarx.fitness.ui.programs.BuilderEntry
import com.volyarx.fitness.ui.programs.BuilderState
import com.volyarx.fitness.ui.workout.CuePhrases
import com.volyarx.fitness.ui.workout.formatClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppLogicTest {
    private val lib = ExerciseLibrary.loadBundled()

    @Test fun builderProducesValidPlansForEveryProtocol() {
        val entries = listOf(BuilderEntry("kb_goblet_squat", 16, reps = 8, sets = 3), BuilderEntry("kb_single_leg_deadlift", 12))
        for (p in BuilderState.protocols) {
            val plan = BuilderState(protocol = p, entries = entries).toPlan(lib, "X")!!
            assertEquals("X", plan.name)
            val segs = TimelineCompiler.compile(plan) { lib[it]?.unilateral == true }
            assertTrue(p.name, segs.any { it.kind == SegmentKind.ACTIVE })
            if (p == WorkoutProtocol.TABATA) assertEquals(8 + 16, segs.count { it.kind == SegmentKind.ACTIVE })
            // unilateral exercise is trained on both sides
            if (p != WorkoutProtocol.EMOM && p != WorkoutProtocol.TABATA) assertTrue(p.name, segs.any { it.side == Side.LEFT } && segs.any { it.side == Side.RIGHT })
        }
        assertNull(BuilderState().toPlan(lib, "X"))
        val round = BuilderState.fromPlan("N", BuilderState(protocol = WorkoutProtocol.STRENGTH_SETS, entries = entries).toPlan(lib, "N")!!)
        assertEquals(entries.map { it.exerciseId }, round.entries.map { it.exerciseId })
        assertEquals(WorkoutProtocol.STRENGTH_SETS, round.protocol)
    }

    @Test fun libraryFilters() {
        val all = lib.all
        assertEquals(all.size, filterExercises(all, LibraryFilter(), emptySet(), AppLanguage.RU).size)
        assertTrue(filterExercises(all, LibraryFilter(query = "swing"), emptySet(), AppLanguage.RU).all { "swing" in it.nameEn.lowercase() || "мах" in it.nameRu.lowercase() || "swing" in it.nameRu.lowercase() })
        assertTrue(filterExercises(all, LibraryFilter(query = "мах"), emptySet(), AppLanguage.RU).isNotEmpty())
        val glutes = filterExercises(all, LibraryFilter(muscle = Muscle.GLUTES, difficulty = Difficulty.BEGINNER, readyOnly = true), emptySet(), AppLanguage.EN)
        assertTrue(glutes.isNotEmpty() && glutes.all { Muscle.GLUTES in it.allMuscles && it.difficulty == Difficulty.BEGINNER && it.isWorkoutReady })
        assertEquals(listOf("kb_deadlift"), filterExercises(all, LibraryFilter(favoritesOnly = true), setOf("kb_deadlift"), AppLanguage.IT).map { it.id })
        // animated exercises come first
        val sorted = filterExercises(all, LibraryFilter(), emptySet(), AppLanguage.RU)
        assertTrue(sorted.first().isWorkoutReady && !sorted.last().isWorkoutReady)
    }

    @Test fun voicePhrasesInAllLanguages() {
        val app = ApplicationProvider.getApplicationContext<android.content.Context>()
        val active = Segment(5, SegmentKind.ACTIVE, 40_000, "kb_goblet_squat", side = Side.NONE)
        val reps = Segment(6, SegmentKind.ACTIVE, null, "kb_single_leg_deadlift", side = Side.LEFT, targetReps = 5)
        val rest = Segment(7, SegmentKind.REST, 20_000, null)
        val expected = mapOf(
            AppLanguage.RU to listOf("Гоблет-присед. 40 секунд", "Левая сторона. 5 повторений", "Осталось 10 секунд", "Осталась 1 секунда", "Отдых. Далее:"),
            AppLanguage.EN to listOf("Goblet Squat. 40 seconds", "Left side. 5 reps", "10 seconds left", "1 second left", "Rest. Next:"),
            AppLanguage.IT to listOf(". 40 secondi", "Lato sinistro. 5 ripetizioni", "Mancano 10 secondi", "Manca 1 secondo", "Recupero. Prossimo:"),
        )
        for ((lang, exp) in expected) {
            val ph = CuePhrases(CuePhrases.localizedContext(app, lang), lib, lang)
            val a = ph.phrase(Cue.SegmentStarted(active, null))!!
            assertTrue("$lang: $a", a.contains(exp[0], ignoreCase = true))
            assertTrue(ph.phrase(Cue.SegmentStarted(reps, null))!!.contains(exp[1]))
            assertEquals(exp[2], ph.phrase(Cue.TimeLeft(10, active)))
            assertEquals(exp[3], ph.phrase(Cue.TimeLeft(1, active)))
            assertTrue(ph.phrase(Cue.SegmentStarted(rest, active))!!.startsWith(exp[4]))
            assertNull(ph.phrase(Cue.SegmentStarted(Segment(1, SegmentKind.COUNTDOWN, 3000), active)))
            assertEquals("3", ph.phrase(Cue.Countdown(3, active)))
        }
    }

    @Test fun clockFormatting() {
        assertEquals("40", formatClock(39_001))
        assertEquals("1", formatClock(1))
        assertEquals("0", formatClock(0))
        assertEquals("1:05", formatClock(65_000))
        assertEquals("12:00", formatClock(720_000))
    }
}
