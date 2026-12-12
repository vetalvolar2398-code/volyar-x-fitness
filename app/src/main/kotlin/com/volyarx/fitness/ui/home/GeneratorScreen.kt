package com.volyarx.fitness.ui.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.R
import com.volyarx.fitness.core.model.UserProfile
import com.volyarx.fitness.engine.workout.program.GeneratedWorkout
import com.volyarx.fitness.engine.workout.program.GeneratorNote
import com.volyarx.fitness.engine.workout.program.TrainingHistory
import com.volyarx.fitness.engine.workout.program.WorkoutGenerator
import com.volyarx.fitness.ui.components.SectionTitle
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.label
import com.volyarx.fitness.ui.programs.PlanPreview
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX

@Composable
fun noteText(n: GeneratorNote): String = stringResource(
    when (n) {
        GeneratorNote.DELOAD_HIGH_RPE -> R.string.note_deload_rpe
        GeneratorNote.PROGRESSION_LOW_RPE -> R.string.note_progression
        GeneratorNote.DELOAD_HIGH_FREQUENCY -> R.string.note_deload_frequency
        GeneratorNote.AGE_CONSERVATIVE -> R.string.note_age
        GeneratorNote.BALLISTICS_LOCKED -> R.string.note_ballistics_locked
        GeneratorNote.RESTRICTIONS_APPLIED -> R.string.note_restrictions
        GeneratorNote.LIMITED_POOL -> R.string.note_limited_pool
    }
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GeneratorScreen(c: AppContainer, initialMinutes: Int, onBack: () -> Unit, onStarted: () -> Unit, onExercise: (String) -> Unit, onProfile: () -> Unit) {
    val lang = LocalAppLanguage.current
    val profile by c.settings.profile.collectAsStateWithLifecycle(null)
    var minutes by remember { mutableIntStateOf(initialMinutes.coerceIn(5, 60)) }
    var seed by remember { mutableLongStateOf(System.currentTimeMillis() / 86_400_000L) }
    var history by remember { mutableStateOf<TrainingHistory?>(null) }
    LaunchedEffect(Unit) { history = c.workouts.history() }
    val p = profile ?: return
    val h = history ?: return
    val gen: GeneratedWorkout = remember(p, h, minutes, seed) { WorkoutGenerator.generate(c.library, p, minutes, h, seed) }
    val title = stringResource(R.string.generated_title, minutes)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.generator_title)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = VX.Black))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkoutGenerator.DURATIONS.forEach { m ->
                    FilterChip(selected = minutes == m, onClick = { minutes = m }, label = { Text(stringResource(R.string.minutes_short, m)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VX.Lime, selectedLabelColor = VX.Black))
                }
            }
            VxCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Text(profileSummary(p, lang), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onProfile) { Text(stringResource(R.string.edit_profile)) }
            }
            if (gen.notes.isNotEmpty()) {
                SectionTitle(stringResource(R.string.generator_notes))
                gen.notes.forEach { Text("• " + noteText(it), color = VX.Warning, style = MaterialTheme.typography.bodySmall) }
            }
            Spacer(Modifier.height(12.dp))
            PlanPreview(gen.plan, c.library, onExercise)
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { seed++ }, Modifier.height(56.dp)) { Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.regenerate)) }
            Button(onClick = { c.workoutController.start(gen.plan.copy(name = title), title, null); onStarted() }, Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VX.Lime, contentColor = VX.Black)) {
                Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.start))
            }
        }
    }
}

fun profileSummary(p: UserProfile, lang: com.volyarx.fitness.core.model.AppLanguage): String = buildString {
    append(p.level.label(lang)).append(" · ").append(p.goal.label(lang)).append(" · ")
    append(p.availableKettlebellsKg.joinToString("/")).append(" kg")
    if (p.pairAvailable) append(" ×2")
    if (p.restrictions.isNotEmpty()) append(" · ").append(p.restrictions.joinToString { it.label(lang) })
}
