package com.volyarx.fitness.ui.profile

import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.R
import com.volyarx.fitness.core.model.UserProfile
import com.volyarx.fitness.data.AppSettings
import com.volyarx.fitness.ui.components.SectionTitle
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.theme.VX
import com.volyarx.fitness.ui.trainer.Motions
import com.volyarx.fitness.ui.trainer.TrainerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun OnboardingScreen(c: AppContainer, onDone: () -> Unit) {
    val settings by c.settings.settings.collectAsStateWithLifecycle(AppSettings())
    var profile by remember { mutableStateOf(UserProfile()) }
    var accepted by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("VOLYAR X", color = VX.Lime, fontWeight = FontWeight.Black, fontSize = 34.sp, letterSpacing = 3.sp)
        Text(stringResource(R.string.onboarding_subtitle), color = VX.TextSecondary)
        TrainerView(Motions.forAsset("motion:kb_goblet_squat"), Modifier.fillMaxWidth().height(220.dp), background = false)
        SectionTitle(stringResource(R.string.language))
        LanguagePicker(settings.language) { l -> scope.launch { c.settings.updateSettings { it.copy(language = l) } } }
        SectionTitle(stringResource(R.string.about_you))
        ProfileEditor(profile) { profile = it }
        VxCard(Modifier.fillMaxWidth().padding(top = 20.dp)) {
            Text(stringResource(R.string.disclaimer_title), fontWeight = FontWeight.Bold, color = VX.Warning)
            Text(stringResource(R.string.disclaimer_full), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(accepted, { accepted = it }, colors = CheckboxDefaults.colors(checkedColor = VX.Lime, checkmarkColor = VX.Black))
                Text(stringResource(R.string.disclaimer_accept), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = {
            scope.launch {
                c.settings.saveProfile(profile)
                c.settings.updateSettings { it.copy(onboardingDone = true, disclaimerAccepted = true) }
                withContext(Dispatchers.Main) { onDone() }
            }
        }, enabled = accepted, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = VX.Lime, contentColor = VX.Black)) {
            Text(stringResource(R.string.get_started))
        }
        Spacer(Modifier.height(24.dp))
    }
}
