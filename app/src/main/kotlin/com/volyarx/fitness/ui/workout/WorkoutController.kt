package com.volyarx.fitness.ui.workout

import android.os.SystemClock
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.data.ActiveWorkout
import com.volyarx.fitness.engine.workout.Cue
import com.volyarx.fitness.engine.workout.MonotonicClock
import com.volyarx.fitness.engine.workout.SetLog
import com.volyarx.fitness.engine.workout.TimelineCompiler
import com.volyarx.fitness.engine.workout.WorkoutEngine
import com.volyarx.fitness.engine.workout.WorkoutPlan
import com.volyarx.fitness.engine.workout.WorkoutSnapshot
import com.volyarx.fitness.engine.workout.WorkoutState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class LiveSession(
    val plan: WorkoutPlan,
    val title: String,
    val programId: String?,
    val startedAtEpochMs: Long,
    val snapshot: WorkoutSnapshot,
    val restored: Boolean = false,
    val lastCue: Cue? = null,
)

data class FinishedSession(
    val plan: WorkoutPlan,
    val title: String,
    val programId: String?,
    val startedAtEpochMs: Long,
    val finishedAtEpochMs: Long,
    val activeMs: Long,
    val completed: Boolean,
    val logs: List<SetLog>,
)

/**
 * Owns the running workout for the whole process (survives rotation and navigation).
 * The engine is driven from the main thread; a checkpoint is persisted on every segment change and
 * periodically, so the session can be restored (paused) after the process is killed.
 */
class WorkoutController(private val c: AppContainer) {
    private val clock = MonotonicClock { SystemClock.elapsedRealtime() }
    private var engine: WorkoutEngine? = null
    private var ticker: Job? = null
    private var lastSaveMs = 0L

    private val _live = MutableStateFlow<LiveSession?>(null)
    val live: StateFlow<LiveSession?> = _live.asStateFlow()
    private val _finished = MutableStateFlow<FinishedSession?>(null)
    val finished: StateFlow<FinishedSession?> = _finished.asStateFlow()
    private val _voice = MutableStateFlow(VoiceStatus.INITIALIZING)
    val voiceStatus: StateFlow<VoiceStatus> = _voice.asStateFlow()

    private val voice by lazy {
        VoiceCoach(c.appContext, c.library) { c.scope.launch { if (engine?.currentState?.isRunning == true) pause() } }
            .also { v -> v.onStatusChanged = { s -> _voice.value = s } }
    }

    init {
        c.scope.launch { c.settings.settings.collect { voice.configure(it) } }
    }

    val hasSession: Boolean get() = _live.value != null

    fun start(plan: WorkoutPlan, title: String, programId: String?) {
        discard()
        val segs = TimelineCompiler.compile(plan) { id -> c.library[id]?.unilateral == true }
        val e = WorkoutEngine(segs, clock)
        engine = e
        _finished.value = null
        e.start()
        _live.value = LiveSession(plan, title, programId, System.currentTimeMillis(), e.snapshot())
        process(e.drainCues())
        persist(force = true)
        startTicker()
    }

    /** Restores an interrupted workout (after process death) in PAUSED state. Returns true if one was found. */
    suspend fun restoreIfAny(): Boolean {
        if (engine != null) return true
        val json = c.settings.activeWorkoutJson.first() ?: return false
        val aw = ActiveWorkout.fromJson(json) ?: run { c.settings.saveActiveWorkout(null); return false }
        val segs = TimelineCompiler.compile(aw.plan) { id -> c.library[id]?.unilateral == true }
        val e = WorkoutEngine(segs, clock)
        val ok = runCatching { e.restore(aw.checkpoint) }.isSuccess
        if (!ok || e.currentState.isFinished) { c.settings.saveActiveWorkout(null); return false }
        engine = e
        _live.value = LiveSession(aw.plan, aw.plan.name, aw.programId, aw.startedAtEpochMs, e.snapshot(), restored = true)
        startTicker()
        return true
    }

    fun pause() = act { it.pause() }
    fun resume() = act { it.resume() }
    fun skip() = act { it.skip() }
    fun restartSegment() = act { it.restartSegment() }
    fun completeSet(reps: Int?) = act { it.completeSet(reps) }
    fun advanceAmrap() = act { it.advanceAmrap() }
    fun stop() = act { it.stop() }

    /** Lifecycle hook: the app went to background / screen locked / incoming call screen. */
    fun onBackgrounded() { if (engine?.currentState?.isRunning == true) pause() }

    private inline fun act(block: (WorkoutEngine) -> Unit) {
        val e = engine ?: return
        block(e)
        process(e.tick())
        publish(e)
        persist(force = true)
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = c.scope.launch {
            while (true) {
                val e = engine ?: break
                val cues = e.tick()
                process(cues)
                publish(e)
                persist(force = cues.any { it is Cue.SegmentStarted })
                if (e.currentState.isFinished) { finish(e); break }
                delay(if (e.currentState.isRunning) 100 else 250)
            }
        }
    }

    private fun publish(e: WorkoutEngine) {
        val cur = _live.value ?: return
        _live.value = cur.copy(snapshot = e.snapshot())
        if (e.currentState.isFinished && ticker?.isActive != true) finish(e)
    }

    private fun process(cues: List<Cue>) {
        if (cues.isEmpty()) return
        // Only the latest SegmentStarted matters if several segments elapsed at once (e.g. after a freeze).
        val lastStart = cues.lastOrNull { it is Cue.SegmentStarted }
        for (cue in cues) {
            if (cue is Cue.SegmentStarted && cue !== lastStart) continue
            voice.handle(cue)
        }
        _live.value = _live.value?.copy(lastCue = cues.last())
    }

    private fun persist(force: Boolean) {
        val e = engine ?: return
        val live = _live.value ?: return
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastSaveMs < 5000) return
        lastSaveMs = now
        val json = if (e.currentState.isFinished) null else ActiveWorkout(live.plan.copy(name = live.title), live.programId, live.startedAtEpochMs, e.checkpoint()).toJson()
        c.scope.launch { c.settings.saveActiveWorkout(json) }
    }

    private fun finish(e: WorkoutEngine) {
        val live = _live.value ?: return
        if (_finished.value != null && engine == null) return
        val snap = e.snapshot()
        _finished.value = FinishedSession(live.plan, live.title, live.programId, live.startedAtEpochMs, System.currentTimeMillis(),
            snap.activeElapsedMs, snap.state == WorkoutState.COMPLETED, snap.logs)
        engine = null
        ticker?.cancel()
        c.scope.launch { c.settings.saveActiveWorkout(null) }
    }

    /** Saves the finished session with user-confirmed reps and RPE. */
    suspend fun saveFinished(logs: List<SetLog>, rpe: Int?): Long? {
        val f = _finished.value ?: return null
        val id = c.workouts.save(f.title, f.programId, f.plan, f.startedAtEpochMs, f.finishedAtEpochMs, f.activeMs, f.completed, rpe, logs)
        clearFinished()
        return id
    }

    fun clearFinished() { _finished.value = null; _live.value = null }

    fun discard() {
        ticker?.cancel(); ticker = null
        engine = null
        _live.value = null
        voice.stopSpeaking()
        c.scope.launch { c.settings.saveActiveWorkout(null) }
    }

    fun testVoice() = voice.test()
}
