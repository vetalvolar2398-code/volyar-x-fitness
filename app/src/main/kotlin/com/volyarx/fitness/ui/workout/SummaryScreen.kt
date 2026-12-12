package com.volyarx.fitness.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.R
import com.volyarx.fitness.engine.workout.Side
import com.volyarx.fitness.ui.components.SectionTitle
import com.volyarx.fitness.ui.components.StatTile
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.programs.Stepper
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummaryScreen(c: AppContainer, onDone: () -> Unit) {
    val lang = LocalAppLanguage.current
    val f by c.workoutController.finished.collectAsStateWithLifecycle()
    val session = f ?: return
    val logs = remember(session) { mutableStateListOf(*session.logs.toTypedArray()) }
    var rpe by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp)) {
            Text(stringResource(if (session.completed) R.string.summary_completed else R.string.summary_stopped), style = MaterialTheme.typography.headlineMedium,
                color = if (session.completed) VX.Lime else VX.Warning)
            Text(session.title, color = VX.TextSecondary)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(formatElapsed(session.activeMs), stringResource(R.string.active_time), Modifier.weight(1f), accent = true)
                StatTile(logs.count { !it.skipped }.toString(), stringResource(R.string.sets_label), Modifier.weight(1f))
                StatTile(logs.sumOf { (it.weightKg ?: 0) * (it.confirmedReps ?: 0) }.toString(), stringResource(R.string.volume_kg), Modifier.weight(1f))
            }
            SectionTitle(stringResource(R.string.rpe_title))
            Text(stringResource(R.string.rpe_body), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..10).forEach { v -> FilterChip(rpe == v, { rpe = if (rpe == v) null else v }, { Text("$v") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VX.Lime, selectedLabelColor = VX.Black)) }
            }
            SectionTitle(stringResource(R.string.confirm_reps))
            Text(stringResource(R.string.summary_reps_body), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
            logs.forEachIndexed { i, l ->
                VxCard(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    val side = when (l.side) { Side.RIGHT -> " · " + stringResource(R.string.side_right); Side.LEFT -> " · " + stringResource(R.string.side_left); Side.NONE -> "" }
                    Text("${c.library[l.exerciseId]?.name(lang) ?: l.exerciseId}$side", fontWeight = FontWeight.SemiBold)
                    Text(listOfNotNull(stringResource(R.string.round_n, l.round), l.weightKg?.let { stringResource(R.string.kg, it) },
                        if (l.skipped) stringResource(R.string.skipped) else null).joinToString(" · "), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    if (!l.skipped) Stepper(stringResource(R.string.reps_label), l.confirmedReps ?: 0, 0, 200) { v -> logs[i] = l.copy(confirmedReps = v.takeIf { it > 0 }) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { c.workoutController.clearFinished(); onDone() }, Modifier.height(56.dp)) { Text(stringResource(R.string.discard)) }
            Button(onClick = { scope.launch { c.workoutController.saveFinished(logs.toList(), rpe); withContext(Dispatchers.Main) { onDone() } } }, Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VX.Lime, contentColor = VX.Black)) { Text(stringResource(R.string.save)) }
        }
    }
}
