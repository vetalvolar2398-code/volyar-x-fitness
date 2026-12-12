package com.volyarx.fitness.core.model

import kotlinx.serialization.Serializable

@Serializable
data class IntSpan(val min: Int, val max: Int) {
    init { require(min in 0..max) { "invalid span $min..$max" } }
}

@Serializable
data class SourceReference(val title: String, val note: String? = null)

/**
 * A single exercise record of the versioned kettlebell encyclopedia.
 * Field names follow the project specification (section 08).
 */
@Serializable
data class Exercise(
    val id: String,
    val slug: String,
    val nameRu: String,
    val nameEn: String,
    val nameIt: String,
    val description: LocalizedText,
    val exerciseFamily: ExerciseFamily,
    val equipmentType: EquipmentType = EquipmentType.KETTLEBELL,
    /** Number of kettlebells used simultaneously (0 for bodyweight drills). */
    val equipmentCount: Int,
    val difficulty: Difficulty,
    val primaryMuscles: List<Muscle>,
    val secondaryMuscles: List<Muscle> = emptyList(),
    val movementPattern: MovementPattern,
    val ballistic: Boolean = false,
    val instructions: LocalizedList,
    val breathingInstructions: LocalizedText,
    val commonMistakes: LocalizedList,
    val safetyWarnings: LocalizedList,
    val contraindications: List<Restriction> = emptyList(),
    /** Ids of exercises that should be mastered first. */
    val prerequisites: List<String> = emptyList(),
    val unilateral: Boolean = false,
    val sideSwitchRequired: Boolean = false,
    val recommendedReps: IntSpan? = null,
    /** Recommended work duration in seconds for timed use. */
    val recommendedDuration: IntSpan? = null,
    /** Motion id in the procedural trainer library, e.g. "motion:kb_swing_2h". Null when none exists. */
    val animationAsset: String? = null,
    val thumbnailAsset: String? = null,
    val animationStatus: AnimationStatus = AnimationStatus.ANIMATION_PENDING,
    val verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED,
    val sourceReferences: List<SourceReference> = emptyList(),
    val alternativeExercises: List<String> = emptyList(),
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.RU -> nameRu
        AppLanguage.EN -> nameEn
        AppLanguage.IT -> nameIt
    }

    val isWorkoutReady: Boolean get() = animationStatus == AnimationStatus.READY && animationAsset != null
    val allMuscles: List<Muscle> get() = primaryMuscles + secondaryMuscles
}

@Serializable
data class ExerciseCatalog(
    val schemaVersion: Int,
    val catalogVersion: String,
    val exercises: List<Exercise>,
)
