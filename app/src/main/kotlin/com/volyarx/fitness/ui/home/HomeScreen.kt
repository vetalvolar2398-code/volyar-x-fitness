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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.R
import com.volyarx.fitness.core.model.UserProfile
import com.volyarx.fitness.data.AppSettings
import com.volyarx.fitness.engine.workout.program.ProgramLibrary
import com.volyarx.fitness.ui.components.Ring
import com.volyarx.fitness.ui.components.SectionTitle
import com.volyarx.fitness.ui.components.StatTile
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.label
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX
import com.volyarx.fitness.ui.trainer.Motions
import com.volyarx.fitness.ui.trainer.TrainerView
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(c: AppContainer, hasActive: Boolean, onResume: () -> Unit, onGenerate: (Int) -> Unit, onProgram: (String) -> Unit, onLibrary: () -> Unit) {
    val lang = LocalAppLanguage.current
    val profile by c.settings.profile.collectAsStateWithLifecycle(UserProfile())
    val settings by c.settings.settings.collectAsStateWithLifecycle(AppSettings())
    val stats by remember { c.workouts.stats() }.collectAsStateWithLifecycle(null)
    val sessions by c.workouts.sessions.collectAsStateWithLifecycle(emptyList())
    var minutes by remember { mutableIntStateOf(20) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("VOLYAR X", color = VX.Lime, fontWeight = FontWeight.Black, fontSize = 26.sp, letterSpacing = 2.sp)
                Text(if (profile.name.isBlank()) stringResource(R.string.home_greeting) else stringResource(R.string.home_greeting_name, profile.name),
                    color = VX.TextSecondary)
            }
            val goal = settings.weeklyGoal
            val done = stats?.sessionsThisWeek ?: 0
            Ring(done.toFloat() / goal, Modifier.size(64.dp), stroke = 6.dp) {
                Text("$done/$goal", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
        if (hasActive) {
            Spacer(Modifier.height(16.dp))
            VxCard(Modifier.fillMaxWidth(), onClick = onResume, highlight = true) {
                Text(stringResource(R.string.home_resume_title), fontWeight = FontWeight.Bold, color = VX.Lime)
                Text(stringResource(R.string.home_resume_body), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(16.dp))
        VxCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_today), style = MaterialTheme.typography.titleLarge)
                    Text("${profile.level.label(lang)} · ${profile.goal.label(lang)}", color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
                TrainerView(Motions.forAsset("motion:kb_swing_2h"), Modifier.size(96.dp), background = false, clearColor = VX.Graphite)
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 15, 20, 30, 45).forEach { m ->
                    FilterChip(selected = minutes == m, onClick = { minutes = m }, label = { Text(stringResource(R.string.minutes_short, m)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VX.Lime, selectedLabelColor = VX.Black))
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = { onGenerate(minutes) }, Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VX.Lime, contentColor = VX.Black)) {
                Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.home_generate))
            }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile((stats?.currentStreakDays ?: 0).toString(), stringResource(R.string.stat_streak), Modifier.weight(1f), accent = true)
            StatTile((stats?.totalActiveMinutes ?: 0).toString(), stringResource(R.string.stat_minutes), Modifier.weight(1f))
            StatTile((stats?.completedSessions ?: 0).toString(), stringResource(R.string.stat_workouts), Modifier.weight(1f))
        }
        SectionTitle(stringResource(R.string.home_programs_for_you))
        val recommended = remember(profile.level) { ProgramLibrary.all.sortedBy { if (it.level == profile.level) 0 else 1 }.take(6) }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(recommended, key = { it.id }) { p ->
                VxCard(Modifier.width(200.dp), onClick = { onProgram(p.id) }) {
                    TrainerView(Motions.forAsset(c.library[p.entries.first().exerciseId]?.animationAsset),
                        Modifier.fillMaxWidth().height(110.dp), playing = false, fixedPhase = 0.4f)
                    Spacer(Modifier.height(8.dp))
                    Text(p.name.get(lang), fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${p.category.label(lang)} · ${stringResource(R.string.minutes_short, p.defaultMinutes)}", color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        sessions.firstOrNull()?.let { s ->
            SectionTitle(stringResource(R.string.home_last_workout))
            VxCard(Modifier.fillMaxWidth()) {
                Text(s.title, fontWeight = FontWeight.Bold)
                Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(s.startedAtEpochMs)), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                Text("${stringResource(R.string.minutes_short, (s.activeDurationMs / 60000).toInt())} · ${pluralStringResource(R.plurals.sets_done, s.setsDone, s.setsDone)}",
                    color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        SectionTitle(stringResource(R.string.home_library))
        VxCard(Modifier.fillMaxWidth(), onClick = onLibrary) {
            Text(stringResource(R.string.home_library_body, c.library.all.size, c.library.workoutReady.size), color = VX.TextSecondary)
        }
        Text(stringResource(R.string.disclaimer_short), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 20.dp))
    }
}
