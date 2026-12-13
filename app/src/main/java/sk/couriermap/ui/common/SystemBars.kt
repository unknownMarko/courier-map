package sk.couriermap.ui.common

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Light status bar icons over dark content, dark icons over light content. Call it from one place only,
 * the navigation host, which knows the screen being shown: two screens setting and restoring the icons
 * themselves undo each other, as the one leaving restores after the one arriving has set.
 */
@Composable
fun StatusBarIcons(light: Boolean) {
    val activity = LocalActivity.current ?: return
    val view = LocalView.current
    SideEffect {
        WindowCompat.getInsetsController(activity.window, view).isAppearanceLightStatusBars = !light
    }
}
