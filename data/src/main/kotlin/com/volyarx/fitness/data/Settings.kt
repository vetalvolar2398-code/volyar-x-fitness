package com.volyarx.fitness.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.volyarx.fitness.core.model.AppLanguage
import com.volyarx.fitness.core.model.FitnessLevel
import com.volyarx.fitness.core.model.Restriction
import com.volyarx.fitness.core.model.TrainingGoal
import com.volyarx.fitness.core.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class AppSettings(
    val language: AppLanguage = AppLanguage.RU,
    val voiceEnabled: Boolean = true,
    val beepsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    /** 0..1, applied to TTS and beeps. */
    val volume: Float = 1f,
    val speechRate: Float = 1f,
    val keepScreenOn: Boolean = true,
    val onboardingDone: Boolean = false,
    val disclaimerAccepted: Boolean = false,
    val weeklyGoal: Int = 3,
)

val Context.volyarPrefs: DataStore<Preferences> by preferencesDataStore(name = "volyar_settings")

/** Profile, settings and the in-flight workout checkpoint, persisted locally with DataStore. */
class SettingsRepository(private val store: DataStore<Preferences>) {
    private object K {
        val name = stringPreferencesKey("p_name")
        val age = intPreferencesKey("p_age")
        val height = intPreferencesKey("p_height")
        val weight = floatPreferencesKey("p_weight")
        val level = stringPreferencesKey("p_level")
        val goal = stringPreferencesKey("p_goal")
        val bells = stringPreferencesKey("p_bells")
        val pair = booleanPreferencesKey("p_pair")
        val restrictions = stringPreferencesKey("p_restrictions")
        val lang = stringPreferencesKey("s_lang")
        val voice = booleanPreferencesKey("s_voice")
        val beeps = booleanPreferencesKey("s_beeps")
        val vibration = booleanPreferencesKey("s_vibration")
        val volume = floatPreferencesKey("s_volume")
        val rate = floatPreferencesKey("s_rate")
        val screenOn = booleanPreferencesKey("s_screen_on")
        val onboarding = booleanPreferencesKey("s_onboarding")
        val disclaimer = booleanPreferencesKey("s_disclaimer")
        val weeklyGoal = intPreferencesKey("s_weekly_goal")
        val activeWorkout = stringPreferencesKey("active_workout")
    }

    val profile: Flow<UserProfile> = store.data.map { p ->
        UserProfile(
            name = p[K.name] ?: "",
            age = p[K.age],
            heightCm = p[K.height],
            weightKg = p[K.weight],
            level = enumOr(p[K.level], FitnessLevel.BEGINNER),
            goal = enumOr(p[K.goal], TrainingGoal.GENERAL_FITNESS),
            availableKettlebellsKg = p[K.bells]?.split(',')?.mapNotNull { it.trim().toIntOrNull() }?.filter { it in 2..64 }?.distinct()?.sorted()
                ?: listOf(12, 16),
            pairAvailable = p[K.pair] ?: false,
            restrictions = p[K.restrictions]?.split(',')?.mapNotNull { s -> Restriction.entries.firstOrNull { it.name == s } }?.toSet() ?: emptySet(),
        )
    }

    val settings: Flow<AppSettings> = store.data.map { p ->
        AppSettings(
            language = AppLanguage.entries.firstOrNull { it.code == p[K.lang] } ?: AppLanguage.RU,
            voiceEnabled = p[K.voice] ?: true,
            beepsEnabled = p[K.beeps] ?: true,
            vibrationEnabled = p[K.vibration] ?: true,
            volume = p[K.volume] ?: 1f,
            speechRate = p[K.rate] ?: 1f,
            keepScreenOn = p[K.screenOn] ?: true,
            onboardingDone = p[K.onboarding] ?: false,
            disclaimerAccepted = p[K.disclaimer] ?: false,
            weeklyGoal = p[K.weeklyGoal] ?: 3,
        )
    }

    suspend fun saveProfile(u: UserProfile) = store.edit { p ->
        p[K.name] = u.name.take(40)
        u.age?.let { p[K.age] = it } ?: p.remove(K.age)
        u.heightCm?.let { p[K.height] = it } ?: p.remove(K.height)
        u.weightKg?.let { p[K.weight] = it } ?: p.remove(K.weight)
        p[K.level] = u.level.name
        p[K.goal] = u.goal.name
        p[K.bells] = u.availableKettlebellsKg.joinToString(",")
        p[K.pair] = u.pairAvailable
        p[K.restrictions] = u.restrictions.joinToString(",") { it.name }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(settings.first())
        store.edit { p ->
            p[K.lang] = next.language.code
            p[K.voice] = next.voiceEnabled
            p[K.beeps] = next.beepsEnabled
            p[K.vibration] = next.vibrationEnabled
            p[K.volume] = next.volume.coerceIn(0f, 1f)
            p[K.rate] = next.speechRate.coerceIn(0.5f, 2f)
            p[K.screenOn] = next.keepScreenOn
            p[K.onboarding] = next.onboardingDone
            p[K.disclaimer] = next.disclaimerAccepted
            p[K.weeklyGoal] = next.weeklyGoal.coerceIn(1, 7)
        }
    }

    /** JSON of [ActiveWorkout], written on every state change so a killed process can resume. */
    val activeWorkoutJson: Flow<String?> = store.data.map { it[K.activeWorkout] }
    suspend fun saveActiveWorkout(json: String?) = store.edit { p -> if (json == null) p.remove(K.activeWorkout) else p[K.activeWorkout] = json }

    private inline fun <reified E : Enum<E>> enumOr(v: String?, d: E): E = enumValues<E>().firstOrNull { it.name == v } ?: d
}
