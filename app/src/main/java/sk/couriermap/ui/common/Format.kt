package sk.couriermap.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.core.os.ConfigurationCompat
import sk.couriermap.R
import sk.couriermap.data.remote.ApiException
import sk.couriermap.util.ApiTime
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun currentLocale(): Locale =
    ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()

@Composable
fun formatKm(km: Double): String {
    val format = NumberFormat.getNumberInstance(currentLocale()).apply { maximumFractionDigits = 0 }
    return stringResource(R.string.unit_km, format.format(km))
}

@Composable
fun formatKg(kg: Double): String {
    val format = NumberFormat.getNumberInstance(currentLocale()).apply { maximumFractionDigits = 1 }
    return stringResource(R.string.unit_kg, format.format(kg))
}

@Composable
fun formatDay(day: LocalDate): String =
    day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(currentLocale()))

@Composable
fun formatShortDay(day: LocalDate): String =
    day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(currentLocale()))

@Composable
fun formatTime(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ApiTime.zone).toLocalTime()
        .format(DateTimeFormatter.ofPattern("HH:mm", currentLocale()))

@Composable
fun errorText(error: Throwable): String = when (error) {
    is ApiException.NotConfigured -> stringResource(R.string.error_not_configured)
    is ApiException.Unavailable -> stringResource(R.string.error_unavailable)
    is ApiException.Unauthorized -> stringResource(R.string.error_unauthorized)
    is ApiException.Forbidden -> stringResource(R.string.error_forbidden, error.path)
    is ApiException.Http -> error.detail?.let { "${error.path}: $it" }
        ?: stringResource(R.string.error_http, error.path, error.status)
    else -> stringResource(R.string.error_unexpected)
}
