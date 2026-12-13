package sk.couriermap.ui.courier

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import sk.couriermap.R
import sk.couriermap.model.Stop
import sk.couriermap.model.StopKind
import sk.couriermap.model.StopResult
import sk.couriermap.ui.common.SheetHeaderHeight
import sk.couriermap.ui.common.formatDay
import sk.couriermap.ui.common.formatKm
import sk.couriermap.ui.common.formatTime

/**
 * The courier's day under the map. Collapsed, it names the courier and the day; expanded, it sums up how
 * the stops went and lists them in visit order, each opening its details.
 *
 * [reveal] says how far the sheet has been pulled up, from 0 when collapsed to 1. Below the header the
 * content fades in with it, so the collapsed sheet shows no half-cut row behind the navigation bar.
 */
@Composable
fun CourierDaySheet(
    state: CourierMapUiState,
    expanded: Boolean,
    reveal: () -> Float,
    onToggle: () -> Unit,
    onRefresh: () -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(modifier) {
        DayHeader(state, expanded, onToggle, onRefresh)
        Column(Modifier.graphicsLayer { alpha = reveal() }) {
            if (state.loaded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DaySummary(state, modifier = Modifier.padding(bottom = if (state.stops.isEmpty()) bottomInset else 0.dp))
            }
            if (state.stops.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LazyColumn(contentPadding = PaddingValues(bottom = bottomInset)) {
                    items(state.stops, key = { it.key }) { stop ->
                        StopRow(stop, selected = stop.key == state.selectedKey, onClick = { onSelect(stop.key) })
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeader(state: CourierMapUiState, expanded: Boolean, onToggle: () -> Unit, onRefresh: () -> Unit) {
    val courier = state.courier
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(SheetHeaderHeight)
            .clickable(
                onClickLabel = stringResource(if (expanded) R.string.stops_hide else R.string.stops_show),
                onClick = onToggle,
            )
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DaySummary(state: CourierMapUiState, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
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

/** One stop: its number in the visit order, coloured by how it went; who and where; when it was visited. */
@Composable
private fun StopRow(stop: Stop, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        StopBadge(stop)
        Column(
            Modifier
                .weight(1f)
                .padding(start = 16.dp),
        ) {
            val recipient = stop.recipient
            val place = listOfNotNull(recipient.address, recipient.city).joinToString(", ").ifEmpty { null }
            Text(
                recipient.name ?: place ?: stringResource(R.string.stop_unknown),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val details = listOfNotNull(
                stringResource(R.string.stop_pickup).takeIf { stop.kind == StopKind.PICKUP },
                place.takeIf { recipient.name != null },
                stop.shipments.size.takeIf { it > 1 }?.let { pluralStringResource(R.plurals.shipments, it, it) },
            )
            if (details.isNotEmpty()) {
                Text(
                    details.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        stop.visitedAt?.let {
            Text(
                formatTime(it),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

/** The stop's number in the visit order on a disc of its result colour; a stop not visited has no number. */
@Composable
private fun StopBadge(stop: Stop) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .background(resultColor(stop.result), CircleShape),
    ) {
        stop.order?.let {
            Text(
                it.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                // The result colours are light on a dark sheet and deep on a light one, so the number takes
                // the sheet's own colour.
                color = MaterialTheme.colorScheme.surface,
                maxLines = 1,
            )
        }
    }
}
