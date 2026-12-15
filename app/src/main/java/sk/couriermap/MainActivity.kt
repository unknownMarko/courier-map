package sk.couriermap

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import sk.couriermap.model.SessionState
import sk.couriermap.model.ThemeMode
import sk.couriermap.ui.MainViewModel
import sk.couriermap.ui.container
import sk.couriermap.ui.map.LocalMapUrl
import sk.couriermap.ui.navigation.AppNavHost
import sk.couriermap.ui.theme.CourierMapTheme

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels {
        viewModelFactory { initializer { MainViewModel(container.auth, container.settings) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition {
            viewModel.session.value is SessionState.Loading || viewModel.theme.value == null || viewModel.mapUrl.value == null
        }
        enableEdgeToEdge()
        setContent {
            val session by viewModel.session.collectAsStateWithLifecycle()
            val theme by viewModel.theme.collectAsStateWithLifecycle()
            val mapUrl by viewModel.mapUrl.collectAsStateWithLifecycle()
            val dark = when (theme) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM, null -> isSystemInDarkTheme()
            }
            CourierMapTheme(darkTheme = dark) {
                val map = mapUrl
                if (session !is SessionState.Loading && theme != null && map != null) {
                    CompositionLocalProvider(LocalMapUrl provides map) {
                        AppNavHost(signedIn = session is SessionState.SignedIn)
                    }
                }
            }
        }
    }
}
