package com.volyarx.fitness.data

import com.volyarx.fitness.engine.workout.EngineCheckpoint
import com.volyarx.fitness.engine.workout.SetLog
import com.volyarx.fitness.engine.workout.WorkoutPlan
import com.volyarx.fitness.engine.workout.program.TrainingHistory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal val dataJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

/** In-flight workout persisted for process-death recovery. */
@Serializable
data class ActiveWorkout(
    val plan: WorkoutPlan,
    val programId: String?,
    val startedAtEpochMs: Long,
    val checkpoint: EngineCheckpoint,
) {
    fun toJson(): String = dataJson.encodeToString(serializer(), this)
    companion object {
        fun fromJson(s: String): ActiveWorkout? = runCatching { dataJson.decodeFromString(serializer(), s) }.getOrNull()
    }
}

data class ProgressStats(
    val totalSessions: Int,
    val completedSessions: Int,
    val totalActiveMinutes: Int,
    val totalVolumeKg: Int,
    val totalReps: Int,
    val sessionsThisWeek: Int,
    val currentStreakDays: Int,
    val averageRpe: Float?,
    /** Minutes of training per day for the last 7 days, oldest first. */
    val last7DaysMinutes: List<Int>,
    /** Volume (kg) per week for the last 8 weeks, oldest first. */
    val weeklyVolume: List<Int>,
)

class WorkoutRepository(private val db: VolyarDatabase, private val zone: () -> ZoneId = { ZoneId.systemDefault() }) {
    private val dao = db.workouts()

    val sessions: Flow<List<WorkoutSessionEntity>> = dao.sessions()
    val exerciseVolume: Flow<List<ExerciseVolumeRow>> = dao.exerciseVolume()

    suspend fun save(
        title: String, programId: String?, plan: WorkoutPlan, startedAt: Long, finishedAt: Long,
        activeMs: Long, completed: Boolean, rpe: Int?, logs: List<SetLog>,
    ): Long {
        val done = logs.filter { !it.skipped }
        val session = WorkoutSessionEntity(
            title = title, programId = programId, protocol = plan.protocol.name,
            startedAtEpochMs = startedAt, finishedAtEpochMs = finishedAt, activeDurationMs = activeMs,
            completed = completed, rpe = rpe?.coerceIn(1, 10), setsDone = done.size,
            confirmedReps = done.sumOf { it.confirmedReps ?: 0 },
            volumeKg = done.sumOf { (it.weightKg ?: 0) * (it.confirmedReps ?: 0) },
        )
        val sets = logs.map {
            SetLogEntity(sessionId = 0, exerciseId = it.exerciseId, round = it.round, setIndex = it.setIndex, side = it.side.name,
                weightKg = it.weightKg, targetReps = it.targetReps, confirmedReps = it.confirmedReps, workMs = it.workMs, skipped = it.skipped)
        }
        return dao.insertSessionWithSets(session, sets)
    }

    suspend fun setRpe(id: Long, rpe: Int?) = dao.setRpe(id, rpe?.coerceIn(1, 10))
    suspend fun delete(id: Long) = dao.deleteSession(id)
    suspend fun deleteAll() = dao.deleteAll()
    suspend fun setsFor(id: Long) = dao.setsFor(id)

    suspend fun history(nowMs: Long = System.currentTimeMillis()): TrainingHistory {
        val recent = dao.recentSessions(50)
        val weekAgo = nowMs - 7L * 24 * 3600 * 1000
        return TrainingHistory(
            completedSessions = recent.count { it.completed },
            sessionsLast7Days = recent.count { it.startedAtEpochMs >= weekAgo },
            recentRpe = recent.mapNotNull { it.rpe }.take(5),
            recentExerciseIds = dao.recentExerciseIds(2).toSet(),
        )
    }

    fun stats(nowMs: () -> Long = { System.currentTimeMillis() }): Flow<ProgressStats> = sessions.map { computeStats(it, nowMs(), zone()) }

    companion object {
        fun computeStats(all: List<WorkoutSessionEntity>, nowMs: Long, zone: ZoneId): ProgressStats {
            fun day(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
            val today = day(nowMs)
            val weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong())
            val days = all.map { day(it.startedAtEpochMs) }.toSet()
            var streak = 0
            var d: LocalDate = if (today in days) today else today.minusDays(1)
            while (d in days) { streak++; d = d.minusDays(1) }
            val last7 = (6 downTo 0).map { back ->
                val dd = today.minusDays(back.toLong())
                (all.filter { day(it.startedAtEpochMs) == dd }.sumOf { it.activeDurationMs } / 60000).toInt()
            }
            val weekly = (7 downTo 0).map { back ->
                val ws = weekStart.minusWeeks(back.toLong())
                all.filter { val x = day(it.startedAtEpochMs); !x.isBefore(ws) && ChronoUnit.DAYS.between(ws, x) < 7 }.sumOf { it.volumeKg }
            }
            val rpes = all.mapNotNull { it.rpe }
            return ProgressStats(
                totalSessions = all.size,
                completedSessions = all.count { it.completed },
                totalActiveMinutes = (all.sumOf { it.activeDurationMs } / 60000).toInt(),
                totalVolumeKg = all.sumOf { it.volumeKg },
                totalReps = all.sumOf { it.confirmedReps },
                sessionsThisWeek = all.count { !day(it.startedAtEpochMs).isBefore(weekStart) },
                currentStreakDays = streak,
                averageRpe = if (rpes.isEmpty()) null else rpes.average().toFloat(),
                last7DaysMinutes = last7,
                weeklyVolume = weekly,
            )
        }
    }
}

class CustomWorkoutRepository(private val db: VolyarDatabase) {
    data class Custom(val id: Long, val name: String, val plan: WorkoutPlan)

    val all: Flow<List<Custom>> = db.customWorkouts().all().map { list -> list.mapNotNull { e -> decode(e) } }

    suspend fun get(id: Long): Custom? = db.customWorkouts().get(id)?.let(::decode)

    suspend fun save(id: Long?, name: String, plan: WorkoutPlan, now: Long = System.currentTimeMillis()): Long {
        val existing = id?.let { db.customWorkouts().get(it) }
        return db.customWorkouts().upsert(
            CustomWorkoutEntity(id = existing?.id ?: 0, name = name.take(60), planJson = dataJson.encodeToString(WorkoutPlan.serializer(), plan),
                createdAtEpochMs = existing?.createdAtEpochMs ?: now, updatedAtEpochMs = now)
        )
    }

    suspend fun delete(id: Long) = db.customWorkouts().delete(id)

    private fun decode(e: CustomWorkoutEntity): Custom? =
        runCatching { Custom(e.id, e.name, dataJson.decodeFromString(WorkoutPlan.serializer(), e.planJson)) }.getOrNull()
}

class FavoritesRepository(private val db: VolyarDatabase) {
    val ids: Flow<Set<String>> = db.favorites().ids().map { it.toSet() }
    suspend fun toggle(id: String, isFavorite: Boolean) =
        if (isFavorite) db.favorites().remove(id) else db.favorites().add(FavoriteEntity(id, System.currentTimeMillis()))
}
