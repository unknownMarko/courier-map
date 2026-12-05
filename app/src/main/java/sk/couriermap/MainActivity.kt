package sk.couriermap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import sk.couriermap.model.SessionState
import sk.couriermap.ui.MainViewModel
import sk.couriermap.ui.container
import sk.couriermap.ui.navigation.AppNavHost
import sk.couriermap.ui.theme.CourierMapTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        viewModelFactory { initializer { MainViewModel(container.auth) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { viewModel.session.value is SessionState.Loading }
        enableEdgeToEdge()
        setContent {
            CourierMapTheme {
                val session by viewModel.session.collectAsStateWithLifecycle()
                if (session !is SessionState.Loading) {
                    AppNavHost(signedIn = session is SessionState.SignedIn)
                }
            }
        }
    }
}
