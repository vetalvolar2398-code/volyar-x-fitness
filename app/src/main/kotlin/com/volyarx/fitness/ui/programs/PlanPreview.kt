package com.volyarx.fitness.ui.programs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.volyarx.fitness.R
import com.volyarx.fitness.core.model.ExerciseLibrary
import com.volyarx.fitness.engine.workout.TimelineCompiler
import com.volyarx.fitness.engine.workout.WorkoutItem
import com.volyarx.fitness.engine.workout.WorkoutPlan
import com.volyarx.fitness.ui.components.Pill
import com.volyarx.fitness.ui.components.SectionTitle
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.label
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX
import com.volyarx.fitness.ui.trainer.Motions
import com.volyarx.fitness.ui.trainer.TrainerView

fun estimateMinutes(plan: WorkoutPlan, lib: ExerciseLibrary): Int {
    val ms = TimelineCompiler.estimateDurationMs(TimelineCompiler.compile(plan) { lib[it]?.unilateral == true })
    return ((ms + 30_000) / 60_000).toInt().coerceAtLeast(1)
}

@Composable
fun itemDescription(item: WorkoutItem): String {
    val parts = mutableListOf<String>()
    if (item.amrapExerciseIds.isNotEmpty()) return stringResource(R.string.amrap_block, item.amrapExerciseIds.size)
    if (item.sets > 1) parts += stringResource(R.string.sets_x, item.sets)
    item.reps?.let { parts += pluralStringResource(R.plurals.reps, it, it) }
    item.workSeconds?.let { parts += stringResource(R.string.seconds_short, it) }
    if (item.unilateral) parts += stringResource(R.string.per_side)
    item.weightKg?.let { parts += stringResource(R.string.kg, it) }
    if (item.emom) parts += "EMOM"
    return parts.joinToString(" · ")
}

@Composable
fun PlanPreview(plan: WorkoutPlan, lib: ExerciseLibrary, onExercise: (String) -> Unit) {
    val lang = LocalAppLanguage.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill(plan.protocol.label(lang), color = VX.Lime, filled = true)
        Pill(stringResource(R.string.minutes_approx, estimateMinutes(plan, lib)))
        if (plan.rounds > 1) Pill(pluralStringResource(R.plurals.rounds, plan.rounds, plan.rounds))
    }
    if (plan.warmUp.isNotEmpty()) {
        SectionTitle(stringResource(R.string.warm_up))
        Text(plan.warmUp.joinToString(" · ") { lib[it.exerciseId]?.name(lang) ?: it.exerciseId }, color = VX.TextSecondary, style = MaterialTheme.typography.bodyMedium)
    }
    SectionTitle(stringResource(R.string.main_block))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        plan.items.forEachIndexed { i, item ->
            val ids = item.amrapExerciseIds.ifEmpty { listOf(item.exerciseId) }
            ids.forEachIndexed { j, id ->
                val e = lib[id]
                VxCard(Modifier.fillMaxWidth(), onClick = { onExercise(id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))) {
                            TrainerView(Motions.forAsset(e?.animationAsset), Modifier.size(56.dp), playing = false, fixedPhase = 0.35f, kbKg = item.weightKg ?: 16, distance = 2.6f)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${i + 1}${if (ids.size > 1) ".${j + 1}" else ""}. ${e?.name(lang) ?: id}", fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val desc = if (ids.size > 1) listOfNotNull(item.amrapReps.getOrNull(j)?.let { pluralStringResource(R.plurals.reps, it, it) },
                                item.weightKg?.let { stringResource(R.string.kg, it) }).joinToString(" · ") else itemDescription(item)
                            Text(desc, color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
    if (plan.coolDown.isNotEmpty()) {
        SectionTitle(stringResource(R.string.cool_down))
        Text(plan.coolDown.joinToString(" · ") { lib[it.exerciseId]?.name(lang) ?: it.exerciseId }, color = VX.TextSecondary, style = MaterialTheme.typography.bodyMedium)
    }
    Spacer(Modifier.padding(8.dp))
}
