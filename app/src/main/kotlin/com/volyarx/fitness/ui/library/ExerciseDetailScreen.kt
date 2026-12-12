package com.volyarx.fitness.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.volyarx.fitness.core.model.AnimationStatus
import com.volyarx.fitness.core.model.VerificationStatus
import com.volyarx.fitness.ui.components.KeyValue
import com.volyarx.fitness.ui.components.Pill
import com.volyarx.fitness.ui.components.SectionTitle
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.label
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX
import com.volyarx.fitness.ui.trainer.Motions
import com.volyarx.fitness.ui.trainer.TrainerView
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetailScreen(c: AppContainer, id: String, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val lang = LocalAppLanguage.current
    val e = c.library[id] ?: run { onBack(); return }
    val favorites by c.favorites.ids.collectAsStateWithLifecycle(emptySet())
    val fav = id in favorites
    val scope = rememberCoroutineScope()
    var playing by remember { mutableStateOf(true) }
    var speed by remember { mutableFloatStateOf(1f) }
    var showMuscles by remember { mutableStateOf(true) }
    var left by remember { mutableStateOf(false) }
    val motion = Motions.forAsset(e.animationAsset, leftSide = left)
    val ready = e.animationStatus == AnimationStatus.READY && motion != null

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(360.dp)) {
            if (ready) TrainerView(motion, Modifier.fillMaxSize(), playing = playing, speed = speed,
                highlighted = if (showMuscles) e.primaryMuscles.toSet() else emptySet(), rotatable = true)
            else Box(Modifier.fillMaxSize().background(VX.Graphite), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Text(stringResource(R.string.animation_pending), fontWeight = FontWeight.Bold, color = VX.Warning)
                    Text(stringResource(R.string.animation_pending_body), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(Modifier.statusBarsPadding().padding(8.dp).fillMaxWidth()) {
                IconButton(onClick = onBack, colors = IconButtonDefaults.iconButtonColors(containerColor = VX.Black.copy(alpha = 0.5f))) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { scope.launch { c.favorites.toggle(id, fav) } }, colors = IconButtonDefaults.iconButtonColors(containerColor = VX.Black.copy(alpha = 0.5f))) {
                    Icon(if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, stringResource(R.string.favorite), tint = if (fav) VX.Lime else VX.Text)
                }
            }
            if (ready) Row(Modifier.align(Alignment.BottomCenter).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { playing = !playing }, colors = IconButtonDefaults.iconButtonColors(containerColor = VX.Lime, contentColor = VX.Black)) {
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, stringResource(if (playing) R.string.pause else R.string.play))
                }
                listOf(0.5f, 1f, 1.5f).forEach { s ->
                    FilterChip(speed == s, { speed = s }, { Text("${s}x") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VX.Lime, selectedLabelColor = VX.Black))
                }
                FilterChip(showMuscles, { showMuscles = !showMuscles }, { Text(stringResource(R.string.muscles)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VX.Lime, selectedLabelColor = VX.Black))
                if (e.unilateral) FilterChip(left, { left = !left }, { Text(stringResource(if (left) R.string.side_left else R.string.side_right)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VX.Lime, selectedLabelColor = VX.Black))
            }
            if (ready) Icon(Icons.Filled.Autorenew, stringResource(R.string.drag_to_rotate), tint = VX.TextSecondary,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 18.dp))
        }
        Column(Modifier.padding(20.dp)) {
            Text(e.name(lang), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(e.difficulty.label(lang), color = VX.Lime, filled = true)
                Pill(e.exerciseFamily.label(lang))
                Pill(stringResource(when (e.equipmentCount) { 0 -> R.string.bells_0; 1 -> R.string.bells_1; else -> R.string.bells_2 }))
                if (e.unilateral) Pill(stringResource(R.string.unilateral))
                if (e.ballistic) Pill(stringResource(R.string.ballistic), color = VX.Warning, filled = true)
            }
            Spacer(Modifier.height(12.dp))
            Text(e.description.get(lang), color = VX.TextSecondary)
            SectionTitle(stringResource(R.string.muscles))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                e.primaryMuscles.forEach { Pill(it.label(lang), color = VX.Lime, filled = true) }
                e.secondaryMuscles.forEach { Pill(it.label(lang)) }
            }
            VxCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                e.recommendedReps?.let { KeyValue(stringResource(R.string.recommended_reps), "${it.min}–${it.max}") }
                e.recommendedDuration?.let { KeyValue(stringResource(R.string.recommended_duration), stringResource(R.string.seconds_range, it.min, it.max)) }
                KeyValue(stringResource(R.string.animation), stringResource(if (ready) R.string.animation_ready else R.string.animation_pending))
                KeyValue(stringResource(R.string.verification), stringResource(when (e.verificationStatus) {
                    VerificationStatus.UNVERIFIED -> R.string.verification_unverified
                    VerificationStatus.AUTOMATED_CHECKS_PASSED -> R.string.verification_automated
                    VerificationStatus.EXPERT_VERIFIED -> R.string.verification_expert
                }))
            }
            if (e.verificationStatus != VerificationStatus.EXPERT_VERIFIED) {
                Text(stringResource(R.string.verification_note), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            }
            Numbered(stringResource(R.string.technique), e.instructions.get(lang))
            SectionTitle(stringResource(R.string.breathing))
            Text(e.breathingInstructions.get(lang))
            Bullets(stringResource(R.string.common_mistakes), e.commonMistakes.get(lang))
            Bullets(stringResource(R.string.safety), e.safetyWarnings.get(lang))
            if (e.contraindications.isNotEmpty()) {
                SectionTitle(stringResource(R.string.contraindications))
                Text(stringResource(R.string.contraindications_body, e.contraindications.joinToString { it.label(lang) }), color = VX.TextSecondary)
            }
            if (e.prerequisites.isNotEmpty()) Links(stringResource(R.string.prerequisites), e.prerequisites, c, onOpen)
            if (e.alternativeExercises.isNotEmpty()) Links(stringResource(R.string.alternatives), e.alternativeExercises, c, onOpen)
            if (e.sourceReferences.isNotEmpty()) {
                SectionTitle(stringResource(R.string.sources))
                e.sourceReferences.forEach { Text("• ${it.title}${it.note?.let { n -> " — $n" } ?: ""}", color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall) }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Numbered(title: String, items: List<String>) {
    SectionTitle(title)
    items.forEachIndexed { i, s ->
        Row(Modifier.padding(vertical = 4.dp)) {
            Box(Modifier.background(VX.Surface, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp)) { Text("${i + 1}", color = VX.Lime, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.padding(4.dp))
            Text(s)
        }
    }
}

@Composable
private fun Bullets(title: String, items: List<String>) {
    if (items.isEmpty()) return
    SectionTitle(title)
    items.forEach { Text("• $it", modifier = Modifier.padding(vertical = 2.dp)) }
}

@Composable
private fun Links(title: String, ids: List<String>, c: AppContainer, onOpen: (String) -> Unit) {
    SectionTitle(title)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ids.mapNotNull { c.library[it] }.forEach { x -> ExerciseRow(x, false, onClick = { onOpen(x.id) }, trailing = {}) }
    }
}
