package com.volyarx.fitness.core.model

import kotlinx.serialization.Serializable

/** Supported UI / content languages. Russian is primary. */
enum class AppLanguage(val code: String) { RU("ru"), EN("en"), IT("it");
    companion object {
        fun fromCode(code: String?): AppLanguage = entries.firstOrNull { it.code == code } ?: RU
    }
}

@Serializable
enum class Muscle {
    QUADRICEPS, HAMSTRINGS, GLUTES, ADDUCTORS, CALVES, HIP_FLEXORS,
    LOWER_BACK, UPPER_BACK, LATS, TRAPS, CHEST,
    FRONT_DELTS, SIDE_DELTS, REAR_DELTS, BICEPS, TRICEPS, FOREARMS,
    ABS, OBLIQUES,
}

@Serializable
enum class ExerciseFamily {
    SWING, CLEAN, SNATCH, PRESS, SQUAT, DEADLIFT, ROW, LUNGE, CORE, CARRY,
    ARMS, CHEST, SHOULDERS, POSTERIOR_CHAIN, GRIP, MOBILITY, WARM_UP, COOL_DOWN,
    SPORT, COMPLEX, CONDITIONING,
}

/** Equipment types. Only KETTLEBELL (+ BODYWEIGHT helpers) are used in v1; the rest exist for expansion. */
@Serializable
enum class EquipmentType {
    KETTLEBELL, BODYWEIGHT, DUMBBELL, BARBELL, RESISTANCE_BAND, PULL_UP_BAR, MACHINE, TRX, MEDICINE_BALL,
}

@Serializable
enum class Difficulty(val level: Int) { BEGINNER(1), INTERMEDIATE(2), ADVANCED(3) }

@Serializable
enum class MovementPattern {
    HINGE, SQUAT, LUNGE, PUSH_VERTICAL, PUSH_HORIZONTAL, PULL_HORIZONTAL, PULL_VERTICAL,
    CARRY, ROTATION, ANTI_ROTATION, CORE_FLEXION, LATERAL_FLEXION, GET_UP, MOBILITY, LOCOMOTION, COMPLEX,
}

/** Physical limitations a user can declare. Exercises list the ones they are contraindicated for. */
@Serializable
enum class Restriction { LOWER_BACK, KNEES, SHOULDERS, WRISTS, HIPS, NECK, HIGH_BLOOD_PRESSURE, PREGNANCY }

/**
 * READY: an animation exists in the motion library and passed automated biomechanical checks.
 * ANIMATION_PENDING: no validated animation yet; the exercise is excluded from automatic workouts.
 */
@Serializable
enum class AnimationStatus { READY, ANIMATION_PENDING }

/**
 * Evidence level of the *animation and technique content*.
 * EXPERT_VERIFIED is never set automatically: it requires sign-off by a qualified coach.
 */
@Serializable
enum class VerificationStatus { UNVERIFIED, AUTOMATED_CHECKS_PASSED, EXPERT_VERIFIED }

@Serializable
enum class FitnessLevel { BEGINNER, INTERMEDIATE, ADVANCED }

@Serializable
enum class TrainingGoal { FAT_LOSS, STRENGTH, ENDURANCE, GENERAL_FITNESS, MUSCLE_GAIN, MOBILITY }
