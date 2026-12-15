package sk.couriermap.ui.dispatch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import kotlinx.coroutines.launch
import sk.couriermap.ui.common.ErrorBanner
import sk.couriermap.ui.common.SHEET_MAX_FRACTION
import sk.couriermap.ui.common.SheetHandle
import sk.couriermap.ui.common.SheetPeek
import sk.couriermap.ui.common.rememberSheetReveal

private val TOP_CLEARANCE = 64.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DispatchScreen(
    viewModel: DispatchViewModel,
    onOpenCourier: (courierId: Long, day: LocalDate, depotId: Long?) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.setLive(true)
        onStopOrDispose { viewModel.setLive(false) }
    }
    val scaffoldState = rememberBottomSheetScaffoldState()
    val sheet = scaffoldState.bottomSheetState
    val expanded = sheet.targetValue == SheetValue.Expanded
    val scope = rememberCoroutineScope()

    BackHandler(enabled = expanded) {
        scope.launch { sheet.partialExpand() }
    }

    val density = LocalDensity.current
    val peek = SheetPeek + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val reveal = rememberSheetReveal(sheet, peek)

    BottomSheetScaffold(
        modifier = reveal.modifier,
        scaffoldState = scaffoldState,
        sheetPeekHeight = peek,
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetContentColor = MaterialTheme.colorScheme.onSurface,
        sheetDragHandle = { SheetHandle() },
        sheetContent = {
            CourierSheet(
                state = state,
                expanded = expanded,
                reveal = reveal::fraction,
                onToggle = {
                    scope.launch {
                        if (sheet.currentValue == SheetValue.Expanded) sheet.partialExpand() else sheet.expand()
                    }
                },
                onRefresh = viewModel::refresh,
                onSelectDay = viewModel::selectDay,
                onPreviousDay = viewModel::previousDay,
                onNextDay = viewModel::nextDay,
                onOpen = { onOpenCourier(it.id, state.day, state.depotId) },
                modifier = Modifier.heightIn(max = windowHeight * SHEET_MAX_FRACTION),
            )
        },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            DispatchMap(
                center = state.depotCenter,
                ready = state.depotKnown,
                couriers = state.couriers,
                positions = state.positions,
                onOpenCourier = { onOpenCourier(it, state.day, state.depotId) },
                viewportInsets = PaddingValues(top = statusBarTop + TOP_CLEARANCE, bottom = peek),
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                Box(Modifier.fillMaxWidth().height(4.dp)) {
                    if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    DepotMenu(
                        depots = state.depots,
                        depotId = state.depotId,
                        depotName = state.depotName,
                        locked = state.depotLocked,
                        onSelect = viewModel::selectDepot,
                    )
                    AccountMenu(
                        session = state.session,
                        theme = theme,
                        onSelectTheme = viewModel::selectTheme,
                        language = viewModel.language,
                        onSelectLanguage = viewModel::selectLanguage,
                        onLogout = viewModel::logout,
                    )
                }
                state.error?.let {
                    ErrorBanner(it, onRetry = viewModel::refresh, modifier = Modifier.padding(horizontal = 12.dp))
                }
            }
        }
    }
}
