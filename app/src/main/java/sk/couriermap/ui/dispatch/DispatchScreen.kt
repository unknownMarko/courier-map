package sk.couriermap.ui.dispatch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import sk.couriermap.ui.common.ErrorBanner
import sk.couriermap.ui.common.LightStatusBarIcons
import sk.couriermap.ui.theme.DarkColors
import sk.couriermap.ui.theme.CourierMapTheme
import java.time.LocalDate

/** How much of the window the expanded courier sheet may cover, so the map stays in sight above it. */
private const val SHEET_MAX_FRACTION = 0.7f

/** How far the sheet is pulled up before the content below its header shows in full. */
private val REVEAL_DISTANCE = 32.dp

/** Room under the status bar that the map's framing leaves for the depot pill floating there. */
private val TOP_CLEARANCE = 64.dp

/**
 * Where a signed-in dispatcher lands: the depot's map across the whole screen with the depot floating at
 * its top right, and the day's couriers in a sheet that pulls up from the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DispatchScreen(
    viewModel: DispatchViewModel,
    onOpenCourier: (courierId: Long, day: LocalDate, depotId: Long?) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scaffoldState = rememberBottomSheetScaffoldState()
    val sheet = scaffoldState.bottomSheetState
    val expanded = sheet.targetValue == SheetValue.Expanded
    val scope = rememberCoroutineScope()

    // The black map runs under the status bar.
    LightStatusBarIcons()

    BackHandler(enabled = expanded) {
        scope.launch { sheet.partialExpand() }
    }

    val density = LocalDensity.current
    val peek = CourierSheetPeek + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }

    // The sheet's offset is its top within the scaffold, so collapsed it sits at the height minus the peek.
    var layoutHeight by remember { mutableIntStateOf(0) }
    val reveal = {
        val offset = runCatching { sheet.requireOffset() }.getOrNull()
        if (offset == null || layoutHeight == 0) {
            if (sheet.currentValue == SheetValue.Expanded) 1f else 0f
        } else {
            val risen = layoutHeight - with(density) { peek.toPx() } - offset
            (risen / with(density) { REVEAL_DISTANCE.toPx() }).coerceIn(0f, 1f)
        }
    }

    BottomSheetScaffold(
        modifier = Modifier.onSizeChanged { layoutHeight = it.height },
        scaffoldState = scaffoldState,
        sheetPeekHeight = peek,
        // The sheet is dark in both themes, like the map it sits on.
        sheetContainerColor = DarkColors.surface,
        sheetContentColor = DarkColors.onSurface,
        sheetDragHandle = { CourierMapTheme(darkTheme = true) { CourierSheetHandle() } },
        sheetContent = {
            CourierMapTheme(darkTheme = true) {
                CourierSheet(
                    state = state,
                    expanded = expanded,
                    reveal = reveal,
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
            }
        },
    ) {
        // The map fills the screen, under the status bar and the sheet; the framing keeps clear of the
        // status bar, the depot pill and the collapsed sheet.
        Box(Modifier.fillMaxSize()) {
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
                DepotMenu(
                    depots = state.depots,
                    depotId = state.depotId,
                    depotName = state.depotName,
                    locked = state.depotLocked,
                    session = state.session,
                    onSelect = viewModel::selectDepot,
                    onLogout = viewModel::logout,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
                state.error?.let {
                    ErrorBanner(it, onRetry = viewModel::refresh, modifier = Modifier.padding(horizontal = 12.dp))
                }
            }
        }
    }
}
