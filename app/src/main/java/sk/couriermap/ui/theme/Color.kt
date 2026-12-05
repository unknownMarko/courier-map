package sk.couriermap.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val Brand = Color(0xFF98CA3C)

internal val LightColors = lightColorScheme(
    primary = Color(0xFF4D7C0F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAF4D6),
    onPrimaryContainer = Color(0xFF1A2E05),
    secondary = Color(0xFF0F172A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1F5F9),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFF2563EB),
    onTertiary = Color.White,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF64748B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFCFD),
    surfaceContainer = Color(0xFFF8FAFC),
    surfaceContainerHigh = Color(0xFFF1F5F9),
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFF84CC16),
    onPrimary = Color(0xFF1A2E05),
    primaryContainer = Color(0xFF223311),
    onPrimaryContainer = Color(0xFFD9F99D),
    secondary = Color(0xFFF1F5F9),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFF1F5F9),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0F172A),
    background = Color(0xFF020617),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF020617),
    surfaceContainerLow = Color(0xFF0B1222),
    surfaceContainer = Color(0xFF0F172A),
    surfaceContainerHigh = Color(0xFF162033),
    surfaceContainerHighest = Color(0xFF1E293B),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF3B0D0D),
    onErrorContainer = Color(0xFFFECACA),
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
