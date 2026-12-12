package com.volyarx.fitness

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.volyarx.fitness.core.model.FitnessLevel
import com.volyarx.fitness.core.model.TrainingGoal
import com.volyarx.fitness.core.model.UserProfile
import com.volyarx.fitness.engine.workout.WorkoutState
import com.volyarx.fitness.engine.workout.program.ProgramLibrary
import com.volyarx.fitness.ui.AppRoot
import com.volyarx.fitness.ui.Routes
import com.volyarx.fitness.ui.trainer.LocalTrainerAnimation
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import android.os.Looper
import java.time.Duration

/**
 * Renders every main screen under Robolectric (JVM, native graphics) and stores screenshots in
 * app/build/outputs/roborazzi. These are JVM renders, not captures from a physical device.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xxhdpi", application = VolyarApp::class)
class ScreensTest {
    @get:Rule val compose = createComposeRule()
    private val c: AppContainer get() = ApplicationProvider.getApplicationContext<VolyarApp>().container

    @Before fun setUp() = runBlocking {
        c.settings.saveProfile(UserProfile("Алекс", 34, 182, 84f, FitnessLevel.INTERMEDIATE, TrainingGoal.GENERAL_FITNESS, listOf(12, 16, 24), pairAvailable = true))
        c.settings.updateSettings { it.copy(onboardingDone = true, disclaimerAccepted = true, voiceEnabled = false, language = com.volyarx.fitness.core.model.AppLanguage.RU) }
    }

    private fun show(route: String) {
        compose.setContent {
            CompositionLocalProvider(LocalTrainerAnimation provides false) {
                AppRoot(c, rememberNavController(), startOverride = route)
            }
        }
        compose.waitForIdle()
    }

    private fun waitText(t: String) = compose.waitUntil(15_000) { compose.onAllNodesWithText(t).fetchSemanticsNodes().isNotEmpty() }

    private fun shot(name: String) = compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")

    @Test fun home() { show(Routes.HOME); waitText("VOLYAR X"); shot("01_home") }
    @Test fun library() { show(Routes.LIBRARY); waitText("Поиск упражнений"); shot("02_library") }
    @Test fun exerciseDetail() { show(Routes.exercise("kb_two_hand_swing")); waitText("ТЕХНИКА"); shot("03_exercise_swing") }
    @Test fun pendingExercise() {
        val pending = c.library.all.first { !it.isWorkoutReady }
        show(Routes.exercise(pending.id)); waitText("Анимация в разработке"); shot("04_exercise_pending")
    }
    @Test fun programs() { show(Routes.PROGRAMS); waitText("Готовые программы".uppercase()); shot("05_programs") }
    @Test fun programDetail() { show(Routes.program(ProgramLibrary.all.first().id)); shot("06_program_detail") }
    @Test fun generator() { show(Routes.generator(20)); waitText("Старт"); shot("07_generator") }
    @Test fun builder() { show(Routes.builder()); shot("08_builder") }
    @Test fun progressEmpty() { show(Routes.PROGRESS); shot("09_progress") }
    @Test fun profile() { show(Routes.PROFILE); waitText("Мои гири".uppercase()); shot("10_profile") }

    @Test fun onboarding() {
        runBlocking { c.settings.updateSettings { it.copy(onboardingDone = false) } }
        show(Routes.ONBOARDING); shot("11_onboarding")
    }

    @Test fun liveWorkoutFlowAndSummary() {
        val tpl = ProgramLibrary.byId("strength_sets")!!
        val plan = ProgramLibrary.build(tpl, c.library, listOf(12, 16, 24), FitnessLevel.INTERMEDIATE, 20)
        compose.runOnUiThread { c.workoutController.start(plan, "Сила", tpl.id) }
        show(Routes.WORKOUT)
        waitText("ПРИГОТОВЬТЕСЬ")
        shot("12_workout_preparation")
        // skip preparation + warm-up until the first open (reps) set
        var guard = 0
        while (c.workoutController.live.value!!.snapshot.segment!!.kind != com.volyarx.fitness.engine.workout.SegmentKind.ACTIVE && guard++ < 20) {
            compose.runOnUiThread { c.workoutController.skip() }
        }
        compose.waitForIdle()
        assertEquals(WorkoutState.ACTIVE_EXERCISE, c.workoutController.live.value!!.snapshot.state)
        waitText("Подход выполнен")
        shot("13_workout_active_reps")
        compose.onNodeWithText("Подход выполнен").performClick()
        waitText("Подтвердите повторения")
        shot("14_workout_confirm_reps")
        compose.onNodeWithText("Сохранить").performClick()
        compose.waitForIdle()
        val log = c.workoutController.live.value!!.snapshot.logs.last()
        assertEquals(tpl.entries.first().reps, log.confirmedReps)
        compose.runOnUiThread { c.workoutController.pause() }
        compose.waitForIdle()
        shot("15_workout_paused")
        compose.runOnUiThread { c.workoutController.stop() }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
        compose.waitForIdle()
        assertNotNull(c.workoutController.finished.value)
        waitText("Тренировка остановлена")
        shot("16_summary")
        compose.onNodeWithText("Сохранить").performClick()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
        compose.waitForIdle()
        compose.waitUntil(15_000) { runBlocking { c.db.workouts().recentSessions(5) }.isNotEmpty() }
        val saved = runBlocking { c.db.workouts().recentSessions(5) }
        assertEquals(1, saved.size)
        assertTrue(saved.first().confirmedReps >= 1)
        shot("17_progress_after")
    }

    @Test @Config(qualifiers = "ru-w891dp-h411dp-land-xxhdpi") fun liveWorkoutLandscape() {
        val tpl = ProgramLibrary.byId("full_body")!!
        val plan = ProgramLibrary.build(tpl, c.library, listOf(16), FitnessLevel.BEGINNER, 20)
        compose.runOnUiThread { c.workoutController.start(plan, "Всё тело", tpl.id) }
        show(Routes.WORKOUT)
        repeat(6) { compose.runOnUiThread { c.workoutController.skip() } }
        compose.waitForIdle()
        shot("18_workout_landscape")
        compose.runOnUiThread { c.workoutController.discard() }
    }

    @Test @Config(qualifiers = "en-w411dp-h891dp-xxhdpi") fun englishHome() {
        runBlocking { c.settings.updateSettings { it.copy(language = com.volyarx.fitness.core.model.AppLanguage.EN) } }
        show(Routes.HOME); waitText("Build my workout"); shot("19_home_en")
    }

    @Test @Config(qualifiers = "it-w411dp-h891dp-xxhdpi") fun italianExercise() {
        runBlocking { c.settings.updateSettings { it.copy(language = com.volyarx.fitness.core.model.AppLanguage.IT) } }
        show(Routes.exercise("kb_goblet_squat")); waitText("Tecnica".uppercase()); shot("20_exercise_it")
    }
}
