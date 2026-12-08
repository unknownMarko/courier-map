package sk.couriermap.ui.dispatch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sk.couriermap.R
import sk.couriermap.ui.common.ErrorBanner
import sk.couriermap.ui.common.formatKm
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DispatchScreen(
    viewModel: DispatchViewModel,
    onOpenCourier: (courierId: Long, day: LocalDate, depotId: Long?) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    DepotSelector(
                        depots = state.depots,
                        depotId = state.depotId,
                        depotName = state.depotName,
                        locked = state.depotLocked,
                        onSelect = viewModel::selectDepot,
                    )
                },
                actions = {
                    IconButton(onClick = viewModel::logout) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = stringResource(R.string.action_logout))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            DayBar(
                day = state.day,
                onSelect = viewModel::selectDay,
                onPrevious = viewModel::previousDay,
                onNext = viewModel::nextDay,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Box(Modifier.fillMaxWidth().height(2.dp)) {
                if (state.loading && !state.refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            state.error?.let {
                ErrorBanner(it, onRetry = viewModel::refresh, modifier = Modifier.padding(12.dp))
            }

            PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (state.loaded && state.couriers.isEmpty()) {
                    Text(
                        stringResource(R.string.no_runs_day),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp)
                            .align(Alignment.TopCenter),
                    )
                } else {
                    CourierList(
                        couriers = state.couriers,
                        onOpen = { onOpenCourier(it.id, state.day, state.depotId) },
                        modifier = Modifier.fillMaxSize(),
                        header = if (state.couriers.isEmpty()) null else {
                            { CourierSummary(state.couriers.size, state.totalKm) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CourierSummary(count: Int, km: Double) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            pluralStringResource(R.plurals.couriers, count, count),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            formatKm(km),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
