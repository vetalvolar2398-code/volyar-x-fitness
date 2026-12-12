package com.volyarx.fitness.core.model

import kotlinx.serialization.Serializable

/** Local-only user profile. Never transmitted anywhere. */
@Serializable
data class UserProfile(
    val name: String = "",
    val age: Int? = null,
    val heightCm: Int? = null,
    val weightKg: Float? = null,
    val level: FitnessLevel = FitnessLevel.BEGINNER,
    val goal: TrainingGoal = TrainingGoal.GENERAL_FITNESS,
    /** Kettlebell weights the user owns, kg. */
    val availableKettlebellsKg: List<Int> = listOf(12, 16),
    /** How many bells of the same weight are available (for double-bell drills). */
    val pairAvailable: Boolean = false,
    val restrictions: Set<Restriction> = emptySet(),
)
