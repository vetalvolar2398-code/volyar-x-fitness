package com.volyarx.fitness.ui.profile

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.BuildConfig
import com.volyarx.fitness.R
import com.volyarx.fitness.core.model.AppLanguage
import com.volyarx.fitness.core.model.FitnessLevel
import com.volyarx.fitness.core.model.Restriction
import com.volyarx.fitness.core.model.TrainingGoal
import com.volyarx.fitness.core.model.UserProfile
import com.volyarx.fitness.data.AppSettings
import com.volyarx.fitness.ui.components.SectionTitle
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.label
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX
import com.volyarx.fitness.ui.workout.VoiceStatus
import kotlinx.coroutines.launch

val KETTLEBELL_SIZES = listOf(4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24, 28, 32, 36, 40, 48)
private val languageNames = mapOf(AppLanguage.RU to "Русский", AppLanguage.EN to "English", AppLanguage.IT to "Italiano")

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(selectedContainerColor = VX.Lime, selectedLabelColor = VX.Black)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileEditor(p: UserProfile, onChange: (UserProfile) -> Unit) {
    val lang = LocalAppLanguage.current
    OutlinedTextField(p.name, { onChange(p.copy(name = it.take(40))) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.name)) }, singleLine = true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        NumberField(stringResource(R.string.age), p.age, 10..100, Modifier.weight(1f)) { onChange(p.copy(age = it)) }
        NumberField(stringResource(R.string.height_cm), p.heightCm, 100..230, Modifier.weight(1f)) { onChange(p.copy(heightCm = it)) }
        NumberField(stringResource(R.string.weight_kg), p.weightKg?.toInt(), 30..250, Modifier.weight(1f)) { onChange(p.copy(weightKg = it?.toFloat())) }
    }
    SectionTitle(stringResource(R.string.level))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FitnessLevel.entries.forEach { l -> FilterChip(p.level == l, { onChange(p.copy(level = l)) }, { Text(l.label(lang)) }, colors = chipColors()) }
    }
    SectionTitle(stringResource(R.string.goal))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TrainingGoal.entries.forEach { g -> FilterChip(p.goal == g, { onChange(p.copy(goal = g)) }, { Text(g.label(lang)) }, colors = chipColors()) }
    }
    SectionTitle(stringResource(R.string.my_kettlebells))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        KETTLEBELL_SIZES.forEach { w ->
            val on = w in p.availableKettlebellsKg
            FilterChip(on, {
                val next = if (on) p.availableKettlebellsKg - w else (p.availableKettlebellsKg + w).sorted()
                if (next.isNotEmpty()) onChange(p.copy(availableKettlebellsKg = next))
            }, { Text(stringResource(R.string.kg, w)) }, colors = chipColors())
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.pair_available), Modifier.weight(1f))
        Switch(p.pairAvailable, { onChange(p.copy(pairAvailable = it)) }, colors = SwitchDefaults.colors(checkedTrackColor = VX.Lime, checkedThumbColor = VX.Black))
    }
    SectionTitle(stringResource(R.string.restrictions))
    Text(stringResource(R.string.restrictions_body), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Restriction.entries.forEach { r ->
            val on = r in p.restrictions
            FilterChip(on, { onChange(p.copy(restrictions = if (on) p.restrictions - r else p.restrictions + r)) }, { Text(r.label(lang)) }, colors = chipColors())
        }
    }
}

@Composable
private fun NumberField(label: String, value: Int?, range: IntRange, modifier: Modifier, onChange: (Int?) -> Unit) {
    var text by remember(value) { mutableStateOf(value?.toString() ?: "") }
    OutlinedTextField(text, { t ->
        text = t.filter { it.isDigit() }.take(3)
        onChange(text.toIntOrNull()?.takeIf { it in range })
    }, modifier, label = { Text(label, maxLines = 1) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}

@Composable
fun LanguagePicker(current: AppLanguage, onPick: (AppLanguage) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppLanguage.entries.forEach { l -> FilterChip(current == l, { onPick(l) }, { Text(languageNames.getValue(l)) }, colors = chipColors()) }
    }
}

@Composable
fun ProfileScreen(c: AppContainer) {
    val profile by c.settings.profile.collectAsStateWithLifecycle(null)
    val settings by c.settings.settings.collectAsStateWithLifecycle(null)
    val voice by c.workoutController.voiceStatus.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var confirmClear by remember { mutableStateOf(false) }
    val p = profile ?: return
    val s = settings ?: return
    fun upd(t: (AppSettings) -> AppSettings) { scope.launch { c.settings.updateSettings(t) } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(stringResource(R.string.tab_profile), style = MaterialTheme.typography.headlineMedium)
        ProfileEditor(p) { np -> scope.launch { c.settings.saveProfile(np) } }

        SectionTitle(stringResource(R.string.language))
        LanguagePicker(s.language) { l -> upd { it.copy(language = l) } }

        SectionTitle(stringResource(R.string.voice_and_sound))
        VxCard(Modifier.fillMaxWidth()) {
            Toggle(stringResource(R.string.voice_coach), s.voiceEnabled) { v -> upd { it.copy(voiceEnabled = v) } }
            Text(stringResource(when (voice) {
                VoiceStatus.READY -> R.string.voice_status_ready
                VoiceStatus.LANGUAGE_MISSING -> R.string.voice_status_missing
                VoiceStatus.UNAVAILABLE -> R.string.voice_status_unavailable
                VoiceStatus.DISABLED -> R.string.voice_status_disabled
                VoiceStatus.INITIALIZING -> R.string.voice_status_init
            }), color = if (voice == VoiceStatus.READY) VX.Lime else VX.Warning, style = MaterialTheme.typography.bodySmall)
            Toggle(stringResource(R.string.beeps), s.beepsEnabled) { v -> upd { it.copy(beepsEnabled = v) } }
            Toggle(stringResource(R.string.vibration), s.vibrationEnabled) { v -> upd { it.copy(vibrationEnabled = v) } }
            Text(stringResource(R.string.volume), color = VX.TextSecondary)
            Slider(s.volume, { v -> upd { it.copy(volume = v) } }, colors = SliderDefaults.colors(thumbColor = VX.Lime, activeTrackColor = VX.Lime))
            Text(stringResource(R.string.speech_rate), color = VX.TextSecondary)
            Slider(s.speechRate, { v -> upd { it.copy(speechRate = v) } }, valueRange = 0.6f..1.6f, colors = SliderDefaults.colors(thumbColor = VX.Lime, activeTrackColor = VX.Lime))
            OutlinedButton(onClick = { c.workoutController.testVoice() }) { Text(stringResource(R.string.test_voice)) }
        }
        SectionTitle(stringResource(R.string.workout_settings))
        VxCard(Modifier.fillMaxWidth()) {
            Toggle(stringResource(R.string.keep_screen_on), s.keepScreenOn) { v -> upd { it.copy(keepScreenOn = v) } }
            Text(stringResource(R.string.weekly_goal, s.weeklyGoal), color = VX.TextSecondary)
            Slider(s.weeklyGoal.toFloat(), { v -> upd { it.copy(weeklyGoal = v.toInt()) } }, valueRange = 1f..7f, steps = 5,
                colors = SliderDefaults.colors(thumbColor = VX.Lime, activeTrackColor = VX.Lime))
        }
        SectionTitle(stringResource(R.string.privacy))
        VxCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.privacy_body), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { confirmClear = true }) { Text(stringResource(R.string.clear_history), color = VX.Error) }
        }
        SectionTitle(stringResource(R.string.about))
        VxCard(Modifier.fillMaxWidth()) {
            Text("VOLYAR X FITNESS ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = VX.Text)
            Text(stringResource(R.string.about_body, c.library.all.size, c.library.workoutReady.size), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.disclaimer_full), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(24.dp))
    }
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text(stringResource(R.string.clear_history_q)) },
        confirmButton = { TextButton(onClick = { scope.launch { c.workouts.deleteAll() }; confirmClear = false }) { Text(stringResource(R.string.delete), color = VX.Error) } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } })
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f))
        Switch(value, onChange, colors = SwitchDefaults.colors(checkedTrackColor = VX.Lime, checkedThumbColor = VX.Black))
    }
}
