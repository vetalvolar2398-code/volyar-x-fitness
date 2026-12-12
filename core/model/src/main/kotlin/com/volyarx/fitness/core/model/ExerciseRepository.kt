package com.volyarx.fitness.core.model

import kotlinx.serialization.json.Json

/** Loads the bundled exercise encyclopedia (classpath resource) and offers lookups. */
class ExerciseLibrary(val catalog: ExerciseCatalog) {
    val all: List<Exercise> = catalog.exercises
    private val byId: Map<String, Exercise> = all.associateBy { it.id }

    operator fun get(id: String): Exercise? = byId[id]
    fun require(id: String): Exercise = byId[id] ?: error("Unknown exercise id: $id")
    val workoutReady: List<Exercise> get() = all.filter { it.isWorkoutReady }

    companion object {
        const val RESOURCE_PATH = "/catalog/exercises.json"
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

        fun parse(text: String): ExerciseLibrary = ExerciseLibrary(json.decodeFromString(ExerciseCatalog.serializer(), text))

        fun loadBundled(): ExerciseLibrary {
            val stream = ExerciseLibrary::class.java.getResourceAsStream(RESOURCE_PATH)
                ?: error("Bundled catalog not found at $RESOURCE_PATH")
            return stream.bufferedReader(Charsets.UTF_8).use { parse(it.readText()) }
        }
    }
}
