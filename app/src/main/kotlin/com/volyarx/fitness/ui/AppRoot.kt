package com.volyarx.fitness.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.R
import com.volyarx.fitness.data.AppSettings
import com.volyarx.fitness.ui.home.GeneratorScreen
import com.volyarx.fitness.ui.home.HomeScreen
import com.volyarx.fitness.ui.library.ExerciseDetailScreen
import com.volyarx.fitness.ui.library.LibraryScreen
import com.volyarx.fitness.ui.profile.OnboardingScreen
import com.volyarx.fitness.ui.profile.ProfileScreen
import com.volyarx.fitness.ui.programs.BuilderScreen
import com.volyarx.fitness.ui.programs.ProgramDetailScreen
import com.volyarx.fitness.ui.programs.ProgramsScreen
import com.volyarx.fitness.ui.progress.ProgressScreen
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX
import com.volyarx.fitness.ui.theme.VolyarTheme
import com.volyarx.fitness.ui.workout.LiveWorkoutScreen
import com.volyarx.fitness.ui.workout.SummaryScreen

object Routes {
    const val HOME = "home"; const val LIBRARY = "library"; const val PROGRAMS = "programs"; const val PROGRESS = "progress"; const val PROFILE = "profile"
    const val EXERCISE = "exercise/{id}"; const val PROGRAM = "program/{id}"; const val BUILDER = "builder?id={id}"; const val GENERATOR = "generator?minutes={minutes}"
    const val WORKOUT = "workout"; const val SUMMARY = "summary"; const val ONBOARDING = "onboarding"
    fun exercise(id: String) = "exercise/$id"
    fun program(id: String) = "program/$id"
    fun builder(id: Long? = null) = if (id == null) "builder" else "builder?id=$id"
    fun generator(minutes: Int) = "generator?minutes=$minutes"
}

private data class Tab(val route: String, val label: Int, val icon: ImageVector)
private val tabs = listOf(
    Tab(Routes.HOME, R.string.tab_home, Icons.Filled.Home),
    Tab(Routes.LIBRARY, R.string.tab_library, Icons.Filled.ViewList),
    Tab(Routes.PROGRAMS, R.string.tab_programs, Icons.Filled.FitnessCenter),
    Tab(Routes.PROGRESS, R.string.tab_progress, Icons.Filled.BarChart),
    Tab(Routes.PROFILE, R.string.tab_profile, Icons.Filled.Person),
)

@Composable
fun AppRoot(c: AppContainer, nav: NavHostController = rememberNavController(), startOverride: String? = null) {
    val settings by c.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    VolyarTheme {
        val s = settings ?: run { Box(Modifier.fillMaxSize()); return@VolyarTheme }
        CompositionLocalProvider(LocalAppLanguage provides s.language) {
            AppNav(c, nav, s, startOverride)
        }
    }
}

@Composable
private fun AppNav(c: AppContainer, nav: NavHostController, settings: AppSettings, startOverride: String?) {
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val live by c.workoutController.live.collectAsStateWithLifecycle()
    val finished by c.workoutController.finished.collectAsStateWithLifecycle()
    LaunchedEffect(finished != null) {
        if (finished != null && route != Routes.SUMMARY) nav.navigate(Routes.SUMMARY) { popUpTo(Routes.HOME) }
    }
    val start = startOverride ?: if (settings.onboardingDone) Routes.HOME else Routes.ONBOARDING
    Scaffold(
        containerColor = VX.Black,
        bottomBar = {
            if (tabs.any { it.route == route }) {
                NavigationBar(containerColor = VX.Graphite) {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = {
                                nav.navigate(t.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true; restoreState = true
                                }
                            },
                            icon = { Icon(t.icon, null) },
                            label = { Text(stringResource(t.label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = VX.Black, indicatorColor = VX.Lime, selectedTextColor = VX.Lime,
                                unselectedIconColor = VX.TextSecondary, unselectedTextColor = VX.TextSecondary),
                        )
                    }
                }
            }
        },
    ) { pad ->
        val startWorkout: () -> Unit = { nav.navigate(Routes.WORKOUT) }
        NavHost(nav, startDestination = start, modifier = Modifier.padding(pad)) {
            composable(Routes.ONBOARDING) { OnboardingScreen(c) { nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } } } }
            composable(Routes.HOME) {
                HomeScreen(c, live != null,
                    onResume = startWorkout,
                    onGenerate = { nav.navigate(Routes.generator(it)) },
                    onProgram = { nav.navigate(Routes.program(it)) },
                    onLibrary = { nav.navigate(Routes.LIBRARY) })
            }
            composable(Routes.LIBRARY) { LibraryScreen(c) { nav.navigate(Routes.exercise(it)) } }
            composable(Routes.EXERCISE, listOf(navArgument("id") { type = NavType.StringType })) { e ->
                ExerciseDetailScreen(c, e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() }, onOpen = { nav.navigate(Routes.exercise(it)) })
            }
            composable(Routes.PROGRAMS) {
                ProgramsScreen(c, onProgram = { nav.navigate(Routes.program(it)) }, onBuilder = { nav.navigate(Routes.builder(it)) },
                    onGenerator = { nav.navigate(Routes.generator(20)) }, onStarted = startWorkout)
            }
            composable(Routes.PROGRAM, listOf(navArgument("id") { type = NavType.StringType })) { e ->
                ProgramDetailScreen(c, e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() }, onStarted = startWorkout,
                    onExercise = { nav.navigate(Routes.exercise(it)) })
            }
            composable(Routes.BUILDER, listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L })) { e ->
                BuilderScreen(c, e.arguments?.getLong("id")?.takeIf { it >= 0 }, onBack = { nav.popBackStack() }, onStarted = startWorkout)
            }
            composable(Routes.GENERATOR, listOf(navArgument("minutes") { type = NavType.IntType; defaultValue = 20 })) { e ->
                GeneratorScreen(c, e.arguments?.getInt("minutes") ?: 20, onBack = { nav.popBackStack() }, onStarted = startWorkout,
                    onExercise = { nav.navigate(Routes.exercise(it)) }, onProfile = { nav.navigate(Routes.PROFILE) })
            }
            composable(Routes.WORKOUT) { LiveWorkoutScreen(c, settings, onExit = { nav.popBackStack() }) }
            composable(Routes.SUMMARY) { SummaryScreen(c) { nav.navigate(Routes.PROGRESS) { popUpTo(Routes.HOME) } } }
            composable(Routes.PROGRESS) { ProgressScreen(c) }
            composable(Routes.PROFILE) { ProfileScreen(c) }
        }
    }
}
