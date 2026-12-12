package com.volyarx.fitness.ui.programs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.R
import com.volyarx.fitness.engine.workout.program.ProgramLibrary
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.label
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProgramDetailScreen(c: AppContainer, id: String, onBack: () -> Unit, onStarted: () -> Unit, onExercise: (String) -> Unit) {
    val lang = LocalAppLanguage.current
    val tpl = ProgramLibrary.byId(id) ?: run { onBack(); return }
    val profile by c.settings.profile.collectAsStateWithLifecycle(null)
    val p = profile ?: return
    var minutes by remember { mutableIntStateOf(tpl.defaultMinutes) }
    val plan = remember(p, minutes) { ProgramLibrary.build(tpl, c.library, p.availableKettlebellsKg, p.level, minutes) }
    val title = tpl.name.get(lang)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = VX.Black))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(tpl.description.get(lang), color = VX.TextSecondary)
            Spacer(Modifier.height(8.dp))
            Text("${tpl.category.label(lang)} · ${tpl.level.label(lang)}", color = VX.Lime)
            if (tpl.fixedRounds == null) {
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 15, 20, 30, 45, 60).forEach { m ->
                        FilterChip(minutes == m, { minutes = m }, { Text(stringResource(R.string.minutes_short, m)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VX.Lime, selectedLabelColor = VX.Black))
                    }
                }
            }
            if (tpl.level.ordinal > p.level.ordinal) {
                VxCard(Modifier.fillMaxWidth().padding(top = 12.dp)) { Text(stringResource(R.string.program_above_level), color = VX.Warning) }
            }
            Spacer(Modifier.height(12.dp))
            PlanPreview(plan, c.library, onExercise)
        }
        Button(onClick = { c.workoutController.start(plan.copy(name = title), title, tpl.id); onStarted() },
            Modifier.fillMaxWidth().padding(16.dp).height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = VX.Lime, contentColor = VX.Black)) {
            Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.start))
        }
    }
}
