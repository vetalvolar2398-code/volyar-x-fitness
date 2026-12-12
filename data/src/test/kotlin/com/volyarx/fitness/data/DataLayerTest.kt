package com.volyarx.fitness.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.volyarx.fitness.core.model.AppLanguage
import com.volyarx.fitness.core.model.FitnessLevel
import com.volyarx.fitness.core.model.Restriction
import com.volyarx.fitness.core.model.UserProfile
import com.volyarx.fitness.engine.workout.EngineCheckpoint
import com.volyarx.fitness.engine.workout.SetLog
import com.volyarx.fitness.engine.workout.Side
import com.volyarx.fitness.engine.workout.WorkoutItem
import com.volyarx.fitness.engine.workout.WorkoutPlan
import com.volyarx.fitness.engine.workout.WorkoutProtocol
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class DataLayerTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var db: VolyarDatabase
    private val plan = WorkoutPlan("p", "Test", WorkoutProtocol.CIRCUIT, listOf(WorkoutItem("kb_goblet_squat", 16, workSeconds = 30, restSeconds = 15)), rounds = 2)

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), VolyarDatabase::class.java).allowMainThreadQueries().build()
    }
    @After fun tearDown() = db.close()

    private fun log(reps: Int?, skipped: Boolean = false) = SetLog(1, "kb_goblet_squat", 1, 1, Side.NONE, 16, 10, reps, 30_000, skipped)

    @Test fun sessionSavedWithSetsAndVolume() = runTest {
        val repo = WorkoutRepository(db)
        val id = repo.save("T", null, plan, 1000, 2000, 600_000, true, 7, listOf(log(10), log(8), log(null), log(null, skipped = true)))
        val s = repo.sessions.first().single()
        assertEquals(id, s.id)
        assertEquals(3, s.setsDone)
        assertEquals(18, s.confirmedReps)
        assertEquals(16 * 18, s.volumeKg)
        assertEquals(4, repo.setsFor(id).size)
        repo.delete(id)
        assertTrue(repo.setsFor(id).isEmpty())
    }

    @Test fun historyFeedsGenerator() = runTest {
        val repo = WorkoutRepository(db)
        val now = 10L * 24 * 3600 * 1000
        repo.save("a", null, plan, now - 9L * 24 * 3600 * 1000, 0, 1, true, 5, listOf(log(5)))
        repo.save("b", null, plan, now - 3600_000, 0, 1, true, 9, listOf(log(5)))
        val h = repo.history(now)
        assertEquals(2, h.completedSessions)
        assertEquals(1, h.sessionsLast7Days)
        assertEquals(9, h.recentRpe.first())
        assertTrue("kb_goblet_squat" in h.recentExerciseIds)
    }

    @Test fun statsStreakAndWeek() {
        val zone = ZoneId.of("Europe/Rome")
        fun at(d: Int, h: Int) = LocalDateTime.of(2026, 3, d, h, 0).atZone(zone).toInstant().toEpochMilli()
        fun s(ms: Long, vol: Int) = WorkoutSessionEntity(title = "", programId = null, protocol = "CIRCUIT", startedAtEpochMs = ms, finishedAtEpochMs = ms,
            activeDurationMs = 20 * 60000L, completed = true, rpe = 6, setsDone = 1, confirmedReps = 10, volumeKg = vol)
        // Wed 11 March 2026 is "today"; sessions on 9, 10, 11 (Mon-Wed) and 5 (Thu last week)
        val all = listOf(s(at(9, 8), 100), s(at(10, 8), 200), s(at(11, 7), 300), s(at(5, 8), 50))
        val st = WorkoutRepository.computeStats(all, at(11, 20), zone)
        assertEquals(3, st.currentStreakDays)
        assertEquals(3, st.sessionsThisWeek)
        assertEquals(600, st.weeklyVolume.last())
        assertEquals(50, st.weeklyVolume[6])
        assertEquals(listOf(20, 0, 0, 0, 20, 20, 20), st.last7DaysMinutes)
        assertEquals(650, st.totalVolumeKg)
    }

    @Test fun customWorkoutsAndFavorites() = runTest {
        val repo = CustomWorkoutRepository(db)
        val id = repo.save(null, "Mine", plan)
        assertEquals(plan, repo.get(id)!!.plan)
        repo.save(id, "Renamed", plan.copy(rounds = 3))
        assertEquals(listOf("Renamed"), repo.all.first().map { it.name })
        val fav = FavoritesRepository(db)
        fav.toggle("kb_deadlift", false)
        assertEquals(setOf("kb_deadlift"), fav.ids.first())
        fav.toggle("kb_deadlift", true)
        assertTrue(fav.ids.first().isEmpty())
    }

    @Test fun settingsAndProfileRoundTrip() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        val repo = SettingsRepository(store)
        assertEquals(AppLanguage.RU, repo.settings.first().language)
        val p = UserProfile("Alex", 35, 180, 80f, FitnessLevel.INTERMEDIATE, availableKettlebellsKg = listOf(24, 16), pairAvailable = true, restrictions = setOf(Restriction.KNEES))
        repo.saveProfile(p)
        assertEquals(p.copy(availableKettlebellsKg = listOf(16, 24)), repo.profile.first())
        repo.updateSettings { it.copy(language = AppLanguage.IT, volume = 3f) }
        assertEquals(AppLanguage.IT, repo.settings.first().language)
        assertEquals(1f, repo.settings.first().volume)
        val aw = ActiveWorkout(plan, "x", 5, EngineCheckpoint(3, 1200, false, 0, 0, 0, 5000, listOf(log(4))))
        repo.saveActiveWorkout(aw.toJson())
        assertEquals(aw, ActiveWorkout.fromJson(repo.activeWorkoutJson.first()!!))
        repo.saveActiveWorkout(null)
        assertEquals(null, repo.activeWorkoutJson.first())
        assertNotNull(ActiveWorkout.fromJson(aw.toJson()))
    }
}
