package sk.couriermap.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable
import sk.couriermap.ui.appViewModel
import sk.couriermap.ui.dispatch.DispatchScreen
import sk.couriermap.ui.dispatch.DispatchViewModel
import sk.couriermap.ui.login.LoginScreen
import sk.couriermap.ui.login.LoginViewModel

@Serializable
data object LoginRoute

@Serializable
data object DispatchRoute

@Composable
fun AppNavHost(signedIn: Boolean) {
    val navController = rememberNavController()

    LaunchedEffect(signedIn) {
        val target: Any = if (signedIn) DispatchRoute else LoginRoute
        val onTarget = navController.currentBackStackEntry?.destination?.route == target::class.qualifiedName
        if (!onTarget) {
            navController.navigate(target) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(navController = navController, startDestination = if (signedIn) DispatchRoute else LoginRoute) {
        composable<LoginRoute> {
            LoginScreen(appViewModel { LoginViewModel(auth, serverUrl) })
        }
        composable<DispatchRoute> {
            DispatchScreen(
                viewModel = appViewModel { DispatchViewModel(auth, dispatch, settings, it) },
                onOpenCourier = {},
            )
        }
    }
}
