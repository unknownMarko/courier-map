package sk.couriermap.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// A black-and-white scheme: black on white in light mode, white on near-black in dark mode, with
// neutral greys between. Colour is left to what carries meaning: errors, stop results and couriers.

internal val LightColors = lightColorScheme(
    primary = Color(0xFF0A0A0A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF0F0F0),
    onPrimaryContainer = Color(0xFF0A0A0A),
    secondary = Color(0xFF262626),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0F0F0),
    onSecondaryContainer = Color(0xFF0A0A0A),
    tertiary = Color(0xFF404040),
    onTertiary = Color.White,
    background = Color.White,
    onBackground = Color(0xFF0A0A0A),
    surface = Color.White,
    onSurface = Color(0xFF0A0A0A),
    surfaceVariant = Color(0xFFF5F5F5),
    onSurfaceVariant = Color(0xFF666666),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF5F5F5),
    surfaceContainerHigh = Color(0xFFEFEFEF),
    surfaceContainerHighest = Color(0xFFE6E6E6),
    inverseSurface = Color(0xFF0A0A0A),
    inverseOnSurface = Color.White,
    inversePrimary = Color.White,
    surfaceTint = Color(0xFF0A0A0A),
    outline = Color(0xFF8C8C8C),
    outlineVariant = Color(0xFFE6E6E6),
    scrim = Color.Black,
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF7A1010),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFF5F5F5),
    onPrimary = Color(0xFF0A0A0A),
    primaryContainer = Color(0xFF262626),
    onPrimaryContainer = Color(0xFFF5F5F5),
    secondary = Color(0xFFD9D9D9),
    onSecondary = Color(0xFF0A0A0A),
    secondaryContainer = Color(0xFF262626),
    onSecondaryContainer = Color(0xFFF5F5F5),
    tertiary = Color(0xFFBFBFBF),
    onTertiary = Color(0xFF0A0A0A),
    background = Color(0xFF0A0A0A),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF0A0A0A),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF1F1F1F),
    onSurfaceVariant = Color(0xFFA3A3A3),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF121212),
    surfaceContainer = Color(0xFF171717),
    surfaceContainerHigh = Color(0xFF1F1F1F),
    surfaceContainerHighest = Color(0xFF292929),
    inverseSurface = Color(0xFFF5F5F5),
    inverseOnSurface = Color(0xFF0A0A0A),
    inversePrimary = Color(0xFF0A0A0A),
    surfaceTint = Color(0xFFF5F5F5),
    outline = Color(0xFF737373),
    outlineVariant = Color(0xFF262626),
    scrim = Color.Black,
    error = Color(0xFFF28B82),
    onError = Color(0xFF3B0A0A),
    errorContainer = Color(0xFF3B1414),
    onErrorContainer = Color(0xFFFDD8D5),
)

@Immutable
data class StatusColors(
    val done: Color,
    val failed: Color,
    val pending: Color,
    val partial: Color,
)

internal val LightStatus = StatusColors(
    done = Color(0xFF059669),
    failed = Color(0xFFDC2626),
    pending = Color(0xFF64748B),
    partial = Color(0xFFD97706),
)

internal val DarkStatus = StatusColors(
    done = Color(0xFF34D399),
    failed = Color(0xFFF87171),
    pending = Color(0xFF94A3B8),
    partial = Color(0xFFFBBF24),
)

val LocalStatusColors = staticCompositionLocalOf { LightStatus }
