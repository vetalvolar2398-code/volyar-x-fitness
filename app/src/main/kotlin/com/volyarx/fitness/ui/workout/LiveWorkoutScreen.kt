package com.volyarx.fitness.ui.workout

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.R
import com.volyarx.fitness.data.AppSettings
import com.volyarx.fitness.engine.workout.SegmentKind
import com.volyarx.fitness.engine.workout.Side
import com.volyarx.fitness.engine.workout.WorkoutSnapshot
import com.volyarx.fitness.engine.workout.WorkoutState
import com.volyarx.fitness.ui.components.Pill
import com.volyarx.fitness.ui.components.Ring
import com.volyarx.fitness.ui.programs.Stepper
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.TimerStyle
import com.volyarx.fitness.ui.theme.VX
import com.volyarx.fitness.ui.trainer.Motions
import com.volyarx.fitness.ui.trainer.TrainerView

/** Elapsed time, floored, always m:ss. */
fun formatElapsed(ms: Long): String { val t = (ms / 1000).toInt(); return "%d:%02d".format(t / 60, t % 60) }

/** Countdown, rounded up so "1" is shown during the last second. */
fun formatClock(ms: Long): String {
    val total = ((ms + 999) / 1000).toInt()
    return if (total >= 60) "%d:%02d".format(total / 60, total % 60) else total.toString()
}

@Composable
private fun stateLabel(s: WorkoutSnapshot): String {
    val st = if (s.state == WorkoutState.PAUSED) s.pausedFrom ?: s.state else s.state
    if (s.emomResting) return stringResource(R.string.state_emom_rest)
    return stringResource(when (st) {
        WorkoutState.PREPARATION -> R.string.state_preparation
        WorkoutState.WARM_UP -> R.string.state_warm_up
        WorkoutState.COUNTDOWN -> R.string.state_countdown
        WorkoutState.ACTIVE_EXERCISE -> R.string.state_active
        WorkoutState.SIDE_SWITCH -> R.string.state_side_switch
        WorkoutState.REST -> R.string.state_rest
        WorkoutState.ROUND_REST -> R.string.state_round_rest
        WorkoutState.COOL_DOWN -> R.string.state_cool_down
        WorkoutState.COMPLETED -> R.string.state_completed
        WorkoutState.CANCELLED -> R.string.state_cancelled
        WorkoutState.PAUSED -> R.string.state_paused
        WorkoutState.IDLE -> R.string.state_preparation
    })
}

private fun stateColor(s: WorkoutSnapshot): Color {
    if (s.emomResting) return VX.TextSecondary
    return when (s.segment?.kind) {
        SegmentKind.ACTIVE -> VX.Lime
        SegmentKind.REST, SegmentKind.ROUND_REST -> Color(0xFF5BC0EB)
        SegmentKind.COUNTDOWN, SegmentKind.SIDE_SWITCH, SegmentKind.PREPARATION -> VX.Warning
        else -> VX.Text
    }
}

@Composable
fun LiveWorkoutScreen(c: AppContainer, settings: AppSettings, onExit: () -> Unit) {
    val live by c.workoutController.live.collectAsStateWithLifecycle()
    val voice by c.workoutController.voiceStatus.collectAsStateWithLifecycle()
    val finished by c.workoutController.finished.collectAsStateWithLifecycle()
    var confirmStop by remember { mutableStateOf(false) }
    var repsDialog by remember { mutableStateOf(false) }
    val view = LocalView.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val haptic = LocalHapticFeedback.current

    DisposableEffect(settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) c.workoutController.onBackgrounded() }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(live == null, finished == null) { if (live == null && finished == null) onExit() }
    BackHandler { confirmStop = true }

    val session = live ?: return
    val s = session.snapshot
    val seg = s.segment
    val exId = when (seg?.kind) {
        SegmentKind.REST, SegmentKind.ROUND_REST -> s.nextWorkSegment?.exerciseId ?: s.currentExerciseId
        else -> s.currentExerciseId
    }
    val exercise = exId?.let { c.library[it] }
    val lang = LocalAppLanguage.current
    val paused = s.state == WorkoutState.PAUSED
    val resting = seg?.kind == SegmentKind.REST || seg?.kind == SegmentKind.ROUND_REST || s.emomResting
    val side = if (resting) s.nextWorkSegment?.side ?: Side.NONE else seg?.side ?: Side.NONE
    val motion = Motions.forAsset(exercise?.animationAsset, leftSide = side == Side.LEFT)
    val openSet = seg?.kind == SegmentKind.ACTIVE && (seg.durationMs == null || (seg.emomWindow && !s.emomResting))
    val amrap = seg?.kind == SegmentKind.ACTIVE && seg.amrapExerciseIds.isNotEmpty()
    val color by animateColorAsState(stateColor(s), label = "stateColor")

    val trainer: @Composable (Modifier) -> Unit = { m ->
        Box(m) {
            TrainerView(motion, Modifier.fillMaxSize(), playing = !paused && s.state.isRunning, speed = if (resting) 0.6f else 1f,
                highlighted = exercise?.primaryMuscles?.toSet().orEmpty(), kbKg = (if (resting) s.nextWorkSegment?.weightKg else seg?.weightKg) ?: 16, background = false)
            if (resting && exercise != null) Pill(stringResource(R.string.next_up), Modifier.align(Alignment.TopCenter).padding(8.dp), color = VX.Lime, filled = true)
            if (voice == VoiceStatus.LANGUAGE_MISSING || voice == VoiceStatus.UNAVAILABLE) {
                Row(Modifier.align(Alignment.BottomCenter).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VolumeOff, null, tint = VX.Warning, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.voice_fallback), color = VX.Warning, fontSize = 12.sp)
                }
            }
        }
    }

    val info: @Composable ColumnScope.() -> Unit = {
        Text(stateLabel(s).uppercase(), color = color, fontWeight = FontWeight.Black, letterSpacing = 2.sp, fontSize = 16.sp)
        Text(exercise?.name(lang) ?: "", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
            val ws = if (resting) s.nextWorkSegment else seg
            ws?.weightKg?.let { Pill(stringResource(R.string.kg, it), color = VX.Lime, filled = true) }
            if (amrap) seg?.amrapReps?.getOrNull(s.amrapPosition % seg.amrapExerciseIds.size)?.let { Pill(pluralStringResource(R.plurals.reps, it, it)) }
            else ws?.targetReps?.let { Pill(pluralStringResource(R.plurals.reps, it, it)) }
            when (side) {
                Side.RIGHT -> Pill(stringResource(R.string.side_right))
                Side.LEFT -> Pill(stringResource(R.string.side_left))
                Side.NONE -> {}
            }
            if (amrap) Pill(stringResource(R.string.amrap_rounds, s.amrapRounds), color = VX.Warning, filled = true)
        }
        Spacer(Modifier.height(12.dp))
        val remaining = s.remainingMs
        val fraction = seg?.durationMs?.let { if (it > 0) (remaining ?: 0).toFloat() / it else 0f } ?: 1f
        Ring(fraction, Modifier.size(176.dp).semantics { contentDescription = "timer" }, stroke = 12.dp, color = color) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (remaining != null) formatClock(remaining) else formatElapsed(s.elapsedInSegmentMs), style = TimerStyle, color = if (paused) VX.TextSecondary else VX.Text)
                if (remaining == null) Text(stringResource(R.string.elapsed), color = VX.TextSecondary, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (seg != null && seg.totalItems > 0) Text(stringResource(R.string.progress_line, seg.itemIndex + 1, seg.totalItems, seg.round, seg.totalRounds),
            color = VX.TextSecondary, fontSize = 13.sp)
        if (!resting) s.nextWorkSegment?.exerciseId?.takeIf { it != exId }?.let { nid ->
            Text(stringResource(R.string.next_exercise, c.library[nid]?.name(lang) ?: nid), color = VX.TextSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(12.dp))
        if (openSet && !paused) {
            Button(onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); repsDialog = true }, Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VX.Lime, contentColor = VX.Black)) {
                Icon(Icons.Filled.Check, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.set_done))
            }
            Spacer(Modifier.height(8.dp))
        }
        if (amrap && !paused) {
            Button(onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); c.workoutController.advanceAmrap() }, Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VX.Lime, contentColor = VX.Black)) { Text(stringResource(R.string.amrap_next)) }
            Spacer(Modifier.height(8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            IconButton(onClick = { c.workoutController.restartSegment() }, Modifier.size(56.dp)) { Icon(Icons.Filled.Replay, stringResource(R.string.restart), Modifier.size(28.dp)) }
            FilledIconButton(onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (paused) c.workoutController.resume() else c.workoutController.pause()
            }, Modifier.size(80.dp), shape = CircleShape, colors = IconButtonDefaults.filledIconButtonColors(containerColor = VX.Lime, contentColor = VX.Black)) {
                Icon(if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause, stringResource(if (paused) R.string.resume else R.string.pause), Modifier.size(40.dp))
            }
            IconButton(onClick = { c.workoutController.skip() }, Modifier.size(56.dp)) { Icon(Icons.Filled.SkipNext, stringResource(R.string.skip), Modifier.size(28.dp)) }
        }
        if (session.restored && paused) Text(stringResource(R.string.restored_note), color = VX.Warning, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
    }

    Column(Modifier.fillMaxSize().background(VX.Black)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { confirmStop = true }) { Icon(Icons.Filled.Close, stringResource(R.string.stop)) }
            Text(session.title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            Text(formatElapsed(s.activeElapsedMs), color = VX.TextSecondary, modifier = Modifier.padding(end = 12.dp))
        }
        LinearProgressIndicator(progress = { s.progress }, Modifier.fillMaxWidth().height(4.dp), color = VX.Lime, trackColor = VX.Surface, drawStopIndicator = {})
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize()) {
                    trainer(Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.weight(1f).fillMaxHeight().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, content = info)
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    trainer(Modifier.fillMaxWidth().weight(1f))
                    info()
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (confirmStop) AlertDialog(onDismissRequest = { confirmStop = false },
        title = { Text(stringResource(R.string.stop_q)) }, text = { Text(stringResource(R.string.stop_body)) },
        confirmButton = { TextButton(onClick = { confirmStop = false; c.workoutController.stop() }) { Text(stringResource(R.string.stop), color = VX.Error) } },
        dismissButton = { TextButton(onClick = { confirmStop = false }) { Text(stringResource(R.string.continue_workout)) } })

    if (repsDialog) {
        var reps by remember { mutableIntStateOf(seg?.targetReps ?: 10) }
        AlertDialog(onDismissRequest = { repsDialog = false },
            title = { Text(stringResource(R.string.confirm_reps)) },
            text = { Column { Text(stringResource(R.string.confirm_reps_body), color = VX.TextSecondary); Stepper(stringResource(R.string.reps_label), reps, 0, 100) { reps = it } } },
            confirmButton = { TextButton(onClick = { repsDialog = false; c.workoutController.completeSet(reps) }) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { repsDialog = false; c.workoutController.completeSet(null) }) { Text(stringResource(R.string.skip_count)) } })
    }
}
