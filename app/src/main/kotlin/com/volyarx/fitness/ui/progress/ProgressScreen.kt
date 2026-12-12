package com.volyarx.fitness.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.R
import com.volyarx.fitness.data.WorkoutSessionEntity
import com.volyarx.fitness.ui.components.BarChart
import com.volyarx.fitness.ui.components.KeyValue
import com.volyarx.fitness.ui.components.SectionTitle
import com.volyarx.fitness.ui.components.StatTile
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

@Composable
fun ProgressScreen(c: AppContainer) {
    val lang = LocalAppLanguage.current
    val stats by remember { c.workouts.stats() }.collectAsStateWithLifecycle(null)
    val sessions by c.workouts.sessions.collectAsStateWithLifecycle(emptyList())
    val volume by c.workouts.exerciseVolume.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<WorkoutSessionEntity?>(null) }
    val locale = Locale.forLanguageTag(lang.code)
    val dayLabels = remember(lang) { (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()).dayOfWeek.getDisplayName(TextStyle.NARROW, locale) } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text(stringResource(R.string.tab_progress), style = MaterialTheme.typography.headlineMedium) }
        val st = stats
        if (st == null || st.totalSessions == 0) {
            item { VxCard(Modifier.fillMaxWidth()) { Text(stringResource(R.string.progress_empty), color = VX.TextSecondary) } }
        }
        if (st != null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(st.completedSessions.toString(), stringResource(R.string.stat_workouts), Modifier.weight(1f), accent = true)
                    StatTile(st.totalActiveMinutes.toString(), stringResource(R.string.stat_minutes), Modifier.weight(1f))
                    StatTile(st.currentStreakDays.toString(), stringResource(R.string.stat_streak), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(st.totalVolumeKg.toString(), stringResource(R.string.volume_kg), Modifier.weight(1f))
                    StatTile(st.totalReps.toString(), stringResource(R.string.stat_reps), Modifier.weight(1f))
                    StatTile(st.averageRpe?.let { "%.1f".format(it) } ?: "—", stringResource(R.string.stat_rpe), Modifier.weight(1f))
                }
            }
            item {
                VxCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.chart_minutes_7d), fontWeight = FontWeight.Bold)
                    BarChart(st.last7DaysMinutes, dayLabels)
                }
            }
            item {
                VxCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.chart_volume_8w), fontWeight = FontWeight.Bold)
                    BarChart(st.weeklyVolume, (8 downTo 1).map { if (it == 1) stringResource(R.string.this_week_short) else "-${it - 1}" })
                }
            }
        }
        if (volume.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.top_exercises)) }
            item {
                VxCard(Modifier.fillMaxWidth()) {
                    volume.take(8).forEach { v -> KeyValue(c.library[v.exerciseId]?.name(lang) ?: v.exerciseId, "${pluralStringResource(R.plurals.sets_done, v.sets, v.sets)} · ${v.reps}") }
                }
            }
        }
        if (sessions.isNotEmpty()) item { SectionTitle(stringResource(R.string.history)) }
        items(sessions, key = { it.id }) { s ->
            VxCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.title, fontWeight = FontWeight.Bold)
                        Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(s.startedAtEpochMs)), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                        Text(listOfNotNull(stringResource(R.string.minutes_short, (s.activeDurationMs / 60000).toInt()), pluralStringResource(R.plurals.sets_done, s.setsDone, s.setsDone),
                            if (s.volumeKg > 0) "${s.volumeKg} kg" else null, s.rpe?.let { "RPE $it" },
                            if (!s.completed) stringResource(R.string.stopped_early) else null).joinToString(" · "),
                            color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { toDelete = s }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = VX.TextSecondary) }
                }
            }
        }
    }
    toDelete?.let { s ->
        AlertDialog(onDismissRequest = { toDelete = null }, title = { Text(stringResource(R.string.delete_session_q)) }, text = { Text(s.title) },
            confirmButton = { TextButton(onClick = { scope.launch { c.workouts.delete(s.id) }; toDelete = null }) { Text(stringResource(R.string.delete), color = VX.Error) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) } })
    }
}
