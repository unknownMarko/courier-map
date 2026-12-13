package sk.couriermap.ui.courier

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import sk.couriermap.R
import sk.couriermap.ui.common.ErrorBanner
import sk.couriermap.ui.common.SHEET_MAX_FRACTION
import sk.couriermap.ui.common.SheetHandle
import sk.couriermap.ui.common.SheetPeek
import sk.couriermap.ui.common.rememberSheetReveal
import sk.couriermap.ui.map.MapStyle
import sk.couriermap.ui.theme.DarkColors
import sk.couriermap.ui.theme.CourierMapTheme
import sk.couriermap.ui.theme.courierColor

/** The fit button's size and its gap above the collapsed sheet. */
private val FIT_BUTTON = 40.dp
private val FIT_BUTTON_GAP = 12.dp

/**
 * One courier's day: the map across the whole screen, under the status bar, and a dark sheet at the
 * bottom with the courier's name and the day that pulls up into the list of stops, as the dispatch map's
 * couriers do. Back leaves by the system gesture, after first lowering an expanded sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourierMapScreen(viewModel: CourierMapViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val color = state.courier?.let { courierColor(it.colorIndex, MapStyle.DARK) } ?: Color.White
    val scaffoldState = rememberBottomSheetScaffoldState()
    val sheet = scaffoldState.bottomSheetState
    val expanded = sheet.targetValue == SheetValue.Expanded
    val scope = rememberCoroutineScope()

    // Fit the camera once when the first stops or track arrive; the button asks for it again.
    var fitSignal by rememberSaveable { mutableIntStateOf(0) }
    val hasGeometry = state.track != null || state.stops.any { it.gps != null }
    LaunchedEffect(hasGeometry) {
        if (hasGeometry && fitSignal == 0) fitSignal = 1
    }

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
        // The sheet is dark in both themes, like the map it sits on.
        sheetContainerColor = DarkColors.surface,
        sheetContentColor = DarkColors.onSurface,
        sheetDragHandle = { CourierMapTheme(darkTheme = true) { SheetHandle() } },
        sheetContent = {
            CourierMapTheme(darkTheme = true) {
                CourierDaySheet(
                    state = state,
                    expanded = expanded,
                    reveal = reveal::fraction,
                    onToggle = {
                        scope.launch {
                            if (sheet.currentValue == SheetValue.Expanded) sheet.partialExpand() else sheet.expand()
                        }
                    },
                    onRefresh = viewModel::refresh,
                    onSelect = viewModel::select,
                    modifier = Modifier.heightIn(max = windowHeight * SHEET_MAX_FRACTION),
                )
            }
        },
    ) {
        // The map fills the screen, under the status bar and the sheet. The framing, and the attribution in
        // its corner, keep clear of both and of the fit button above the sheet.
        val fitButtonRoom = if (hasGeometry) FIT_BUTTON + FIT_BUTTON_GAP else 0.dp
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
                viewportInsets = PaddingValues(top = statusBarTop, bottom = peek + fitButtonRoom),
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

                if (hasGeometry) {
                    SmallFloatingActionButton(
                        onClick = { fitSignal++ },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = FIT_BUTTON_GAP, bottom = peek + FIT_BUTTON_GAP)
                            .size(FIT_BUTTON),
                    ) {
                        Icon(Icons.Outlined.ZoomOutMap, contentDescription = stringResource(R.string.map_fit))
                    }
                }
            }
        }
    }

    state.selected?.let { stop ->
        CourierMapTheme(darkTheme = true) {
            ModalBottomSheet(onDismissRequest = { viewModel.select(null) }) {
                StopDetails(stop)
            }
        }
    }
}
