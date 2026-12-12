package com.volyarx.fitness.ui.programs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.R
import com.volyarx.fitness.core.model.ExerciseLibrary
import com.volyarx.fitness.core.model.UserProfile
import com.volyarx.fitness.engine.workout.WorkoutItem
import com.volyarx.fitness.engine.workout.WorkoutPlan
import com.volyarx.fitness.engine.workout.WorkoutProtocol
import com.volyarx.fitness.engine.workout.program.WarmUps
import com.volyarx.fitness.ui.components.SectionTitle
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.label
import com.volyarx.fitness.ui.library.ExerciseRow
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX
import kotlinx.coroutines.launch

data class BuilderEntry(val exerciseId: String, val weightKg: Int?, val reps: Int = 10, val sets: Int = 3)

/** Editable state of the workout builder; [toPlan] is pure and unit-tested. */
data class BuilderState(
    val name: String = "",
    val protocol: WorkoutProtocol = WorkoutProtocol.CIRCUIT,
    val entries: List<BuilderEntry> = emptyList(),
    val rounds: Int = 3,
    val workSeconds: Int = 40,
    val restSeconds: Int = 20,
    val roundRestSeconds: Int = 60,
    val setRestSeconds: Int = 60,
    val warmUp: Boolean = true,
) {
    val usesReps: Boolean get() = protocol in setOf(WorkoutProtocol.REPS, WorkoutProtocol.STRENGTH_SETS, WorkoutProtocol.EMOM)
    val usesSets: Boolean get() = protocol in setOf(WorkoutProtocol.REPS, WorkoutProtocol.STRENGTH_SETS)

    fun toPlan(lib: ExerciseLibrary, fallbackName: String): WorkoutPlan? {
        if (entries.isEmpty()) return null
        val uni = { id: String -> lib[id]?.unilateral == true }
        val items = entries.map { e ->
            when (protocol) {
                WorkoutProtocol.REPS, WorkoutProtocol.STRENGTH_SETS -> WorkoutItem(e.exerciseId, e.weightKg, reps = e.reps, sets = e.sets,
                    restBetweenSetsSeconds = setRestSeconds, restSeconds = restSeconds, unilateral = uni(e.exerciseId))
                WorkoutProtocol.EMOM -> WorkoutItem(e.exerciseId, e.weightKg, reps = e.reps, emom = true)
                WorkoutProtocol.TABATA -> WorkoutItem(e.exerciseId, e.weightKg, workSeconds = 20, sets = 8, restBetweenSetsSeconds = 10, restSeconds = 60)
                else -> WorkoutItem(e.exerciseId, e.weightKg, workSeconds = workSeconds, restSeconds = restSeconds, unilateral = uni(e.exerciseId))
            }
        }
        return WorkoutPlan(
            id = "custom", name = name.ifBlank { fallbackName }, protocol = protocol, items = items,
            rounds = if (protocol == WorkoutProtocol.TABATA) 1 else rounds.coerceIn(1, 30),
            roundRestSeconds = roundRestSeconds,
            warmUp = if (warmUp) WarmUps.standard else emptyList(),
            coolDown = if (warmUp) WarmUps.coolDown else emptyList(),
        )
    }

    companion object {
        val protocols = listOf(WorkoutProtocol.CIRCUIT, WorkoutProtocol.TIMED, WorkoutProtocol.HIIT, WorkoutProtocol.TABATA,
            WorkoutProtocol.EMOM, WorkoutProtocol.REPS, WorkoutProtocol.STRENGTH_SETS)

        fun fromPlan(name: String, plan: WorkoutPlan): BuilderState {
            val first = plan.items.first()
            return BuilderState(
                name = name, protocol = plan.protocol,
                entries = plan.items.map { BuilderEntry(it.exerciseId, it.weightKg, it.reps ?: 10, it.sets) },
                rounds = plan.rounds, workSeconds = first.workSeconds ?: 40, restSeconds = first.restSeconds,
                roundRestSeconds = plan.roundRestSeconds, setRestSeconds = first.restBetweenSetsSeconds.takeIf { it > 0 } ?: 60,
                warmUp = plan.warmUp.isNotEmpty(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BuilderScreen(c: AppContainer, customId: Long?, onBack: () -> Unit, onStarted: () -> Unit) {
    val lang = LocalAppLanguage.current
    val profile by c.settings.profile.collectAsStateWithLifecycle(UserProfile())
    var state by remember { mutableStateOf(BuilderState()) }
    var picking by remember { mutableStateOf(false) }
    var savedId by remember { mutableStateOf(customId) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(customId) { customId?.let { id -> c.customWorkouts.get(id)?.let { state = BuilderState.fromPlan(it.name, it.plan) } } }
    val fallback = stringResource(R.string.builder_default_name)
    val plan = state.toPlan(c.library, fallback)
    val chip = FilterChipDefaults.filterChipColors(selectedContainerColor = VX.Lime, selectedLabelColor = VX.Black)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.builder_title)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = VX.Black))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            OutlinedTextField(state.name, { state = state.copy(name = it.take(60)) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.name)) }, singleLine = true)
            SectionTitle(stringResource(R.string.protocol))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BuilderState.protocols.forEach { p -> FilterChip(state.protocol == p, { state = state.copy(protocol = p) }, { Text(p.label(lang)) }, colors = chip) }
            }
            VxCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                if (state.protocol != WorkoutProtocol.TABATA) Stepper(stringResource(if (state.protocol == WorkoutProtocol.EMOM) R.string.rounds_emom else R.string.rounds_label), state.rounds, 1, 30) { state = state.copy(rounds = it) }
                if (!state.usesReps && state.protocol != WorkoutProtocol.TABATA) {
                    Stepper(stringResource(R.string.work_seconds), state.workSeconds, 10, 180, 5) { state = state.copy(workSeconds = it) }
                    Stepper(stringResource(R.string.rest_seconds), state.restSeconds, 0, 180, 5) { state = state.copy(restSeconds = it) }
                }
                if (state.usesSets) {
                    Stepper(stringResource(R.string.set_rest_seconds), state.setRestSeconds, 15, 300, 15) { state = state.copy(setRestSeconds = it) }
                    Stepper(stringResource(R.string.rest_seconds), state.restSeconds, 0, 300, 15) { state = state.copy(restSeconds = it) }
                }
                if (state.protocol != WorkoutProtocol.TABATA && state.protocol != WorkoutProtocol.EMOM)
                    Stepper(stringResource(R.string.round_rest_seconds), state.roundRestSeconds, 0, 300, 15) { state = state.copy(roundRestSeconds = it) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.include_warm_up), Modifier.weight(1f))
                    Switch(state.warmUp, { state = state.copy(warmUp = it) }, colors = SwitchDefaults.colors(checkedTrackColor = VX.Lime, checkedThumbColor = VX.Black))
                }
            }
            SectionTitle(stringResource(R.string.exercises)) {
                TextButton(onClick = { picking = true }) { Icon(Icons.Filled.Add, null); Text(stringResource(R.string.add)) }
            }
            if (state.entries.isEmpty()) Text(stringResource(R.string.builder_empty), color = VX.TextSecondary)
            state.entries.forEachIndexed { i, en ->
                val e = c.library[en.exerciseId]
                VxCard(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}. ${e?.name(lang) ?: en.exerciseId}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { state = state.copy(entries = state.entries.move(i, -1)) }, enabled = i > 0) { Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_up)) }
                        IconButton(onClick = { state = state.copy(entries = state.entries.move(i, 1)) }, enabled = i < state.entries.lastIndex) { Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.move_down)) }
                        IconButton(onClick = { state = state.copy(entries = state.entries.filterIndexed { j, _ -> j != i }) }) { Icon(Icons.Filled.Close, stringResource(R.string.delete)) }
                    }
                    fun upd(n: BuilderEntry) { state = state.copy(entries = state.entries.mapIndexed { j, x -> if (j == i) n else x }) }
                    if (e != null && e.equipmentCount > 0) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        profile.availableKettlebellsKg.forEach { w -> FilterChip(en.weightKg == w, { upd(en.copy(weightKg = w)) }, { Text(stringResource(R.string.kg, w)) }, colors = chip) }
                    }
                    if (state.usesReps) Stepper(stringResource(R.string.reps_label), en.reps, 1, 50) { upd(en.copy(reps = it)) }
                    if (state.usesSets) Stepper(stringResource(R.string.sets_label), en.sets, 1, 10) { upd(en.copy(sets = it)) }
                }
            }
            plan?.let { Text(stringResource(R.string.minutes_approx, estimateMinutes(it, c.library)), color = VX.Lime, modifier = Modifier.padding(vertical = 8.dp)) }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { plan?.let { p -> scope.launch { savedId = c.customWorkouts.save(savedId, p.name, p) } } }, enabled = plan != null, modifier = Modifier.height(56.dp)) {
                Text(stringResource(if (savedId != null) R.string.saved_update else R.string.save))
            }
            Button(onClick = { plan?.let { p -> c.workoutController.start(p, p.name, savedId?.let { "custom:$it" }); onStarted() } }, enabled = plan != null,
                modifier = Modifier.weight(1f).height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = VX.Lime, contentColor = VX.Black)) {
                Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.start))
            }
        }
    }
    if (picking) {
        var q by remember { mutableStateOf("") }
        val list = remember(q, lang) { c.library.workoutReady.filter { q.isBlank() || it.name(lang).contains(q, ignoreCase = true) }.sortedBy { it.name(lang) } }
        AlertDialog(onDismissRequest = { picking = false }, confirmButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.done)) } },
            title = { Text(stringResource(R.string.add_exercise)) },
            text = {
                Column {
                    OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.search)) }, singleLine = true)
                    Text(stringResource(R.string.builder_only_ready), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 6.dp))
                    LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(list, key = { it.id }) { e ->
                            ExerciseRow(e, false, onClick = {
                                val w = if (e.equipmentCount == 0) null else profile.availableKettlebellsKg.sorted().let { it.getOrNull(it.size / 2) }
                                state = state.copy(entries = state.entries + BuilderEntry(e.id, w))
                            }, trailing = { Icon(Icons.Filled.Add, null, tint = VX.Lime) })
                        }
                    }
                }
            })
    }
}

private fun <T> List<T>.move(i: Int, d: Int): List<T> {
    val j = i + d
    if (j !in indices) return this
    return toMutableList().also { val t = it[i]; it[i] = it[j]; it[j] = t }
}

@Composable
fun Stepper(label: String, value: Int, min: Int, max: Int, step: Int = 1, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f), color = VX.TextSecondary)
        IconButton(onClick = { onChange((value - step).coerceAtLeast(min)) }, enabled = value > min) { Icon(Icons.Filled.Remove, "−") }
        Text(value.toString(), fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        IconButton(onClick = { onChange((value + step).coerceAtMost(max)) }, enabled = value < max) { Icon(Icons.Filled.Add, "+") }
    }
}
