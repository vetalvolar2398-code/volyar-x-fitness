package com.volyarx.fitness.ui.programs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.R
import com.volyarx.fitness.data.CustomWorkoutRepository
import com.volyarx.fitness.engine.workout.program.ProgramLibrary
import com.volyarx.fitness.ui.components.Pill
import com.volyarx.fitness.ui.components.SectionTitle
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.label
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX
import com.volyarx.fitness.ui.trainer.Motions
import com.volyarx.fitness.ui.trainer.TrainerView
import kotlinx.coroutines.launch

@Composable
fun ProgramsScreen(c: AppContainer, onProgram: (String) -> Unit, onBuilder: (Long?) -> Unit, onGenerator: () -> Unit, onStarted: () -> Unit) {
    val lang = LocalAppLanguage.current
    val custom by c.customWorkouts.all.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<CustomWorkoutRepository.Custom?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text(stringResource(R.string.tab_programs), style = MaterialTheme.typography.headlineMedium) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VxCard(Modifier.weight(1f), onClick = onGenerator, highlight = true) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = VX.Lime)
                    Text(stringResource(R.string.generator_title), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.generator_body), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
                VxCard(Modifier.weight(1f), onClick = { onBuilder(null) }) {
                    Icon(Icons.Filled.Build, null, tint = VX.Lime)
                    Text(stringResource(R.string.builder_title), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.builder_body), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (custom.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.my_workouts)) }
            items(custom, key = { "c${it.id}" }) { w ->
                VxCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(w.name, fontWeight = FontWeight.Bold)
                            Text("${w.plan.protocol.label(lang)} · ${stringResource(R.string.minutes_approx, estimateMinutes(w.plan, c.library))}",
                                color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { toDelete = w }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = VX.TextSecondary) }
                        IconButton(onClick = { onBuilder(w.id) }) { Icon(Icons.Filled.Edit, stringResource(R.string.edit), tint = VX.TextSecondary) }
                        IconButton(onClick = { c.workoutController.start(w.plan, w.name, "custom:${w.id}"); onStarted() }) {
                            Icon(Icons.Filled.PlayArrow, stringResource(R.string.start), tint = VX.Lime)
                        }
                    }
                }
            }
        }
        item { SectionTitle(stringResource(R.string.programs_library)) }
        items(ProgramLibrary.all, key = { it.id }) { p ->
            VxCard(Modifier.fillMaxWidth(), onClick = { onProgram(p.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TrainerView(Motions.forAsset(c.library[p.entries.first().exerciseId]?.animationAsset), Modifier.size(72.dp), playing = false, fixedPhase = 0.4f, distance = 2.6f)
                    Column(Modifier.weight(1f)) {
                        Text(p.name.get(lang), fontWeight = FontWeight.Bold)
                        Text(p.description.get(lang), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Pill(p.category.label(lang), color = VX.Lime, filled = true)
                            Pill(p.protocol.label(lang))
                        }
                    }
                }
            }
        }
    }
    toDelete?.let { w ->
        AlertDialog(onDismissRequest = { toDelete = null }, title = { Text(stringResource(R.string.delete_workout_q)) }, text = { Text(w.name) },
            confirmButton = { TextButton(onClick = { scope.launch { c.customWorkouts.delete(w.id) }; toDelete = null }) { Text(stringResource(R.string.delete), color = VX.Error) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) } })
    }
}
