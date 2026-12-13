package sk.couriermap.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable
import sk.couriermap.ui.appViewModel
import sk.couriermap.ui.common.StatusBarIcons
import sk.couriermap.ui.courier.CourierMapScreen
import sk.couriermap.ui.courier.CourierMapViewModel
import sk.couriermap.ui.dispatch.DispatchScreen
import sk.couriermap.ui.dispatch.DispatchViewModel
import sk.couriermap.ui.login.LoginScreen
import sk.couriermap.ui.login.LoginViewModel
import sk.couriermap.ui.theme.CourierMapTheme

@Serializable
data object LoginRoute

@Serializable
data object DispatchRoute

/** One courier's day on the map. [day] is an ISO date; [depotId] is the depot the list was filtered to. */
@Serializable
data class CourierRoute(val courierId: Long, val day: String, val depotId: Long? = null)

@Composable
fun AppNavHost(signedIn: Boolean) {
    val navController = rememberNavController()

    // Only a change of session moves between login and the app, so screens above the dispatch list
    // (a courier's map) survive recreation.
    LaunchedEffect(signedIn) {
        val onLogin = navController.currentBackStackEntry?.destination?.hasRoute<LoginRoute>() == true
        if (signedIn == onLogin) {
            val target: Any = if (signedIn) DispatchRoute else LoginRoute
            navController.navigate(target) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // The maps are black in both themes and run under the status bar, so its icons are light over them.
    val entry by navController.currentBackStackEntryAsState()
    val overMap = entry?.destination?.let { it.hasRoute<DispatchRoute>() || it.hasRoute<CourierRoute>() } == true
    StatusBarIcons(light = CourierMapTheme.dark || overMap)

    NavHost(navController = navController, startDestination = if (signedIn) DispatchRoute else LoginRoute) {
        composable<LoginRoute> {
            LoginScreen(appViewModel { LoginViewModel(auth, settings) })
        }
        composable<DispatchRoute> {
            DispatchScreen(
                viewModel = appViewModel { DispatchViewModel(auth, dispatch, settings, it) },
                onOpenCourier = { courierId, day, depotId ->
                    navController.navigate(CourierRoute(courierId, day.toString(), depotId)) { launchSingleTop = true }
                },
            )
        }
        composable<CourierRoute> {
            CourierMapScreen(appViewModel { CourierMapViewModel(dispatch, it) })
        }
    }
}
