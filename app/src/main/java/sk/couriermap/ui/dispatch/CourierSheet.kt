package sk.couriermap.ui.dispatch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import sk.couriermap.R
import sk.couriermap.model.Courier
import sk.couriermap.ui.common.formatDay
import sk.couriermap.ui.common.formatKm
import java.time.LocalDate

private val HANDLE_TOP = 10.dp
private val HANDLE_HEIGHT = 4.dp
private val HANDLE_BOTTOM = 4.dp
private val HEADER_HEIGHT = 60.dp

/** How much of the courier sheet shows above the map while it is collapsed: the handle and the header. */
val CourierSheetPeek = HANDLE_TOP + HANDLE_HEIGHT + HANDLE_BOTTOM + HEADER_HEIGHT

/** The sheet's drag handle, slimmer than Material's so the collapsed sheet hides less of the map. */
@Composable
fun CourierSheetHandle() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = HANDLE_TOP, bottom = HANDLE_BOTTOM),
    ) {
        Box(
            Modifier
                .size(width = 32.dp, height = HANDLE_HEIGHT)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), CircleShape),
        )
    }
}

/**
 * The day's couriers under the map. Collapsed, it shows how many there are; expanded, the day can be
 * switched and a courier opened.
 *
 * [reveal] says how far the sheet has been pulled up, from 0 when collapsed to 1. Below the header the
 * content fades in with it, so the collapsed sheet shows no half-cut row behind the navigation bar.
 */
@Composable
fun CourierSheet(
    state: DispatchUiState,
    expanded: Boolean,
    reveal: () -> Float,
    onToggle: () -> Unit,
    onRefresh: () -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpen: (Courier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(modifier) {
        SheetHeader(state, expanded, onToggle, onRefresh)
        Column(Modifier.graphicsLayer { alpha = reveal() }) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DayBar(
                day = state.day,
                onSelect = onSelectDay,
                onPrevious = onPreviousDay,
                onNext = onNextDay,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (state.loaded && state.couriers.isEmpty()) {
                Text(
                    stringResource(R.string.no_runs_day),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp)
                        .padding(bottom = bottomInset),
                )
            } else {
                CourierList(
                    couriers = state.couriers,
                    onOpen = onOpen,
                    contentPadding = PaddingValues(bottom = bottomInset),
                )
            }
        }
    }
}

@Composable
private fun SheetHeader(state: DispatchUiState, expanded: Boolean, onToggle: () -> Unit, onRefresh: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(HEADER_HEIGHT)
            .clickable(
                onClickLabel = stringResource(if (expanded) R.string.couriers_hide else R.string.couriers_show),
                onClick = onToggle,
            )
            .padding(start = 20.dp, end = 8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            val count = state.couriers.size
            Text(
                if (state.loaded) pluralStringResource(R.plurals.couriers, count, count) else stringResource(R.string.couriers_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
            val day = if (state.isToday) stringResource(R.string.day_today, formatDay(state.day)) else formatDay(state.day)
            Text(
                listOfNotNull(day, state.totalKm.takeIf { it > 0 }?.let { formatKm(it) }).joinToString(" · "),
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
