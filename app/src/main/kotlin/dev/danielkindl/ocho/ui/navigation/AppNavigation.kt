package dev.danielkindl.ocho.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.danielkindl.ocho.domain.model.SessionRequest
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.ui.home.HomeScreen
import dev.danielkindl.ocho.ui.licenses.LicensesScreen
import dev.danielkindl.ocho.ui.session.SessionScreen
import dev.danielkindl.ocho.ui.settings.SettingsScreen
import dev.danielkindl.ocho.ui.setup.WorkoutSetupScreen

private const val ROUTE_HOME = "home"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_LICENSES = "licenses"

/**
 * One setup destination for every mode, rather than one per mode.
 *
 * Three modes across separate setup and session routes would have meant six
 * destinations to keep in step. The mode travels as an argument instead, with the id of
 * a preset if one was opened.
 */
private const val ROUTE_SETUP = "setup/{mode}?preset={preset}"

/**
 * One session destination for every mode.
 *
 * `first` and `second` carry whatever the mode needs: interval for EMOM, work and
 * rest for Tabata, or work and rest for Custom. `third` carries Custom's set count.
 * Deliberately generic names, because naming
 * them after one mode's meaning would mislead in the other two.
 */
internal const val ROUTE_SESSION = "session/{mode}/{total}/{first}/{second}/{third}"

/** Builds a concrete setup route. */
internal fun setupRoute(mode: WorkoutMode, presetId: String? = null): String =
    "setup/${mode.name}" + presetId?.let { "?preset=$it" }.orEmpty()

/** Builds a concrete session route from a request, flattening it to arguments. */
internal fun sessionRoute(request: SessionRequest): String = when (request) {
    is SessionRequest.Emom -> sessionRoute(
        WorkoutMode.EMOM,
        request.config.totalDurationMillis,
        request.config.intervalMillis,
    )

    is SessionRequest.Tabata -> sessionRoute(
        WorkoutMode.TABATA,
        request.config.totalDurationMillis,
        request.config.workMillis,
        request.config.restMillis,
    )

    is SessionRequest.Amrap -> sessionRoute(
        WorkoutMode.AMRAP,
        request.config.totalDurationMillis,
    )

    is SessionRequest.Custom -> sessionRoute(
        WorkoutMode.CUSTOM,
        request.config.totalDurationMillis,
        request.config.workMillis,
        request.config.restMillis,
        request.config.setCount.toLong(),
    )
}

private fun sessionRoute(
    mode: WorkoutMode,
    total: Long,
    first: Long = 0L,
    second: Long = 0L,
    third: Long = 0L,
): String = "session/${mode.name}/$total/$first/$second/$third"

/** Opens the session screen. Once, also when Start is tapped twice. */
private fun NavController.openSession(request: SessionRequest) =
    navigate(sessionRoute(request)) { launchSingleTop = true }

/**
 * Opens straight into a workout that is already running, which is what happens when
 * the user taps the ongoing notification.
 *
 * Runs once for each time the graph is composed: re-navigating on every state change
 * would trap the user on the session screen. A rotation composes the graph again but
 * restores the session screen too, and a second one on top would have to be closed
 * separately.
 */
@Composable
internal fun OpenRunningSession(
    navController: NavController,
    activeRequest: () -> SessionRequest?,
) {
    LaunchedEffect(Unit) {
        val request = activeRequest() ?: return@LaunchedEffect
        if (navController.currentDestination?.route != ROUTE_SESSION) {
            navController.navigate(sessionRoute(request))
        }
    }
}

/**
 * The whole navigation graph: home, setup, session, settings and licences.
 *
 * Session configuration travels as route arguments rather than shared state, so the
 * session view model reads its durations from `SavedStateHandle` and survives
 * rotation without any extra save and restore code.
 */
@Composable
fun AppNavigation(activeSessionViewModel: ActiveSessionViewModel = hiltViewModel()) {
    val navController = rememberNavController()

    OpenRunningSession(navController, activeSessionViewModel::activeSessionRequest)

    NavHost(navController = navController, startDestination = ROUTE_HOME) {

        composable(ROUTE_HOME) {
            HomeScreen(
                onOpenMode = { mode -> navController.navigate(setupRoute(mode)) },
                onOpenPreset = { preset -> navController.navigate(setupRoute(preset.mode, preset.id)) },
                onStartSession = navController::openSession,
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
            )
        }

        composable(
            route = ROUTE_SETUP,
            arguments = listOf(
                navArgument("mode") { type = NavType.StringType },
                navArgument("preset") {
                    type = NavType.StringType
                    nullable = true
                },
            ),
        ) {
            WorkoutSetupScreen(
                onStartSession = navController::openSession,
                onNavigateUp = { navController.navigateUp() },
            )
        }

        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                onNavigateUp = { navController.navigateUp() },
                onOpenLicenses = { navController.navigate(ROUTE_LICENSES) },
            )
        }

        composable(ROUTE_LICENSES) {
            LicensesScreen(onNavigateUp = { navController.navigateUp() })
        }

        composable(
            route = ROUTE_SESSION,
            arguments = listOf(
                navArgument("mode") { type = NavType.StringType },
                navArgument("total") { type = NavType.LongType },
                navArgument("first") { type = NavType.LongType },
                navArgument("second") { type = NavType.LongType },
                navArgument("third") { type = NavType.LongType },
            ),
        ) {
            SessionScreen(
                // Pops the session itself rather than popping back to setup. Resuming
                // from the notification navigates straight here from home, so setup
                // may not be on the stack at all and targeting it would pop nothing.
                onSessionFinished = {
                    navController.popBackStack(ROUTE_SESSION, inclusive = true)
                },
            )
        }
    }
}
