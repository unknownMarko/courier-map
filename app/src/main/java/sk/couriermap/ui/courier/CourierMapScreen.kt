package sk.couriermap.ui.courier

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sk.couriermap.R
import sk.couriermap.model.StopResult
import sk.couriermap.ui.common.ErrorBanner
import sk.couriermap.ui.common.LightStatusBarIcons
import sk.couriermap.ui.common.formatDay
import sk.couriermap.ui.common.formatKm
import sk.couriermap.ui.common.formatTime
import sk.couriermap.ui.map.MapStyle
import sk.couriermap.ui.theme.DarkColors
import sk.couriermap.ui.theme.CourierMapTheme
import sk.couriermap.ui.theme.courierColor

/** The panel's rounded top, as on the courier sheet of the dispatch map. */
private val PANEL_SHAPE = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)

/** The panel's header row, as tall as the courier sheet's on the dispatch map. */
private val HEADER_HEIGHT = 60.dp

/**
 * One courier's day: the map across the whole screen, under the status bar, and a dark panel at the
 * bottom with the courier's name, the day and how the stops went. Back leaves by the system gesture.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourierMapScreen(viewModel: CourierMapViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val courier = state.courier
    val color = courier?.let { courierColor(it.colorIndex, MapStyle.DARK) } ?: Color.White

    // Fit the camera once when the first stops or track arrive; the button asks for it again.
    var fitSignal by rememberSaveable { mutableIntStateOf(0) }
    val hasGeometry = state.track != null || state.stops.any { it.gps != null }
    LaunchedEffect(hasGeometry) {
        if (hasGeometry && fitSignal == 0) fitSignal = 1
    }

    // The black map runs under the status bar.
    LightStatusBarIcons()

    val density = LocalDensity.current
    var bottomInset by remember { mutableStateOf(0.dp) }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(
        Modifier
            .fillMaxSize()
            .background(DarkColors.background),
    ) {
        CourierMap(
            stops = state.stops,
            track = state.track,
            color = color,
            selectedKey = state.selectedKey,
            onSelect = viewModel::select,
            fitSignal = fitSignal,
            viewportInsets = PaddingValues(top = statusBarTop, bottom = bottomInset),
            modifier = Modifier.fillMaxSize(),
        )

        // Everything over the map is dark in both themes, like the map itself.
        CourierMapTheme(darkTheme = true) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                Box(Modifier.fillMaxWidth().height(4.dp)) {
                    if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                state.error?.let {
                    ErrorBanner(it, onRetry = viewModel::refresh, modifier = Modifier.padding(horizontal = 12.dp))
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { bottomInset = with(density) { it.height.toDp() } },
            ) {
                if (hasGeometry) {
                    SmallFloatingActionButton(onClick = { fitSignal++ }, modifier = Modifier.padding(12.dp)) {
                        Icon(Icons.Outlined.ZoomOutMap, contentDescription = stringResource(R.string.map_fit))
                    }
                }
                CourierPanel(state, onRefresh = viewModel::refresh)
            }

            state.selected?.let { stop ->
                ModalBottomSheet(onDismissRequest = { viewModel.select(null) }) {
                    StopDetails(stop)
                }
            }
        }
    }
}

/** The courier and the day on top, with a refresh; below them, once loaded, how the day's stops went. */
@Composable
private fun CourierPanel(state: CourierMapUiState, onRefresh: () -> Unit) {
    val courier = state.courier
    Surface(shape = PANEL_SHAPE, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HEADER_HEIGHT)
                    .padding(start = 20.dp, end = 8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        courier?.name ?: stringResource(R.string.courier_unknown, state.courierId),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val day = if (state.isToday) stringResource(R.string.day_today, formatDay(state.day)) else formatDay(state.day)
                    Text(
                        listOfNotNull(day, courier?.km?.takeIf { it > 0 }?.let { formatKm(it) }).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.action_refresh))
                }
            }
            if (state.loaded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DaySummary(state)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DaySummary(state: CourierMapUiState) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.stops.isEmpty()) {
            Text(stringResource(R.string.courier_no_stops), style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        Text(
            listOf(
                pluralStringResource(R.plurals.stops, state.stops.size, state.stops.size),
                pluralStringResource(R.plurals.shipments, state.shipments, state.shipments),
            ).joinToString(" · "),
            style = MaterialTheme.typography.titleSmall,
        )
        val counts = state.counts
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(
                StopResult.DONE to counts.done,
                StopResult.PARTIAL to counts.partial,
                StopResult.FAILED to counts.failed,
                StopResult.PENDING to counts.pending,
            ).filter { it.second > 0 }.forEach { (result, count) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Dot(resultColor(result))
                    Text("${stringResource(resultLabel(result))} $count", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        val notes = listOfNotNull(
            state.track?.lastAt?.let { stringResource(R.string.courier_last_position, formatTime(it)) }
                ?: stringResource(R.string.courier_no_track),
            counts.unlocated.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.stops_unlocated, it, it) },
        )
        Text(
            notes.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
