package com.volyarx.fitness

import android.app.Application
import android.content.Context
import com.volyarx.fitness.core.model.ExerciseLibrary
import com.volyarx.fitness.data.CustomWorkoutRepository
import com.volyarx.fitness.data.FavoritesRepository
import com.volyarx.fitness.data.SettingsRepository
import com.volyarx.fitness.data.VolyarDatabase
import com.volyarx.fitness.data.WorkoutRepository
import com.volyarx.fitness.data.volyarPrefs
import com.volyarx.fitness.ui.workout.WorkoutController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency container: everything is local, there is no network layer. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val library: ExerciseLibrary by lazy { ExerciseLibrary.loadBundled() }
    val db: VolyarDatabase by lazy { VolyarDatabase.create(appContext) }
    val settings by lazy { SettingsRepository(appContext.volyarPrefs) }
    val workouts by lazy { WorkoutRepository(db) }
    val customWorkouts by lazy { CustomWorkoutRepository(db) }
    val favorites by lazy { FavoritesRepository(db) }
    val workoutController by lazy { WorkoutController(this) }
}

class VolyarApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

val Context.container: AppContainer get() = (applicationContext as VolyarApp).container
