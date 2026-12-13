package sk.couriermap.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalDarkTheme = staticCompositionLocalOf { false }

object CourierMapTheme {
    val status: StatusColors
        @Composable get() = LocalStatusColors.current

    val dark: Boolean
        @Composable get() = LocalDarkTheme.current
}

@Composable
fun CourierMapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(
        LocalStatusColors provides if (darkTheme) DarkStatus else LightStatus,
        LocalDarkTheme provides darkTheme,
    ) {
        MaterialTheme(colorScheme = colors, shapes = AppShapes) {
            // Text and icons outside a Surface take the theme's colour too, not the black Compose
            // falls back to, which would vanish on the dark background.
            CompositionLocalProvider(LocalContentColor provides colors.onBackground, content = content)
        }
    }
}
