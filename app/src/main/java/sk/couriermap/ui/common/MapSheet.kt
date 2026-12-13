package sk.couriermap.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// The dark sheets that pull up over a map from the bottom of the screen: the dispatch map's couriers
// and a courier's stops.

private val HANDLE_TOP = 10.dp
private val HANDLE_HEIGHT = 4.dp
private val HANDLE_BOTTOM = 4.dp

/** The sheet's header row, which stays in sight while the sheet is collapsed. */
val SheetHeaderHeight = 60.dp

/** How much of the sheet shows above the map while it is collapsed: the handle and the header. */
val SheetPeek = HANDLE_TOP + HANDLE_HEIGHT + HANDLE_BOTTOM + SheetHeaderHeight

/** How much of the window the expanded sheet may cover, so the map stays in sight above it. */
const val SHEET_MAX_FRACTION = 0.7f

/** How far the sheet is pulled up before the content below its header shows in full. */
private val REVEAL_DISTANCE = 32.dp

/** The sheet's drag handle, slimmer than Material's so the collapsed sheet hides less of the map. */
@Composable
fun SheetHandle() {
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
 * How far a bottom sheet has been pulled up: [fraction] goes from 0 when collapsed to 1 once the sheet
 * has risen a little, so what lies below the header can fade in and the collapsed sheet shows no
 * half-cut row behind the navigation bar. Put [modifier] on the BottomSheetScaffold, whose height the
 * sheet's offset is measured against.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Stable
class SheetReveal internal constructor(private val sheet: SheetState) {
    private var layoutHeight by mutableIntStateOf(0)
    internal var peekPx = 0f
    internal var distancePx = 1f

    val modifier: Modifier = Modifier.onSizeChanged { layoutHeight = it.height }

    fun fraction(): Float {
        val offset = runCatching { sheet.requireOffset() }.getOrNull()
        if (offset == null || layoutHeight == 0) return if (sheet.currentValue == SheetValue.Expanded) 1f else 0f
        // The offset is the sheet's top, so collapsed it sits at the height minus the peek.
        val risen = layoutHeight - peekPx - offset
        return (risen / distancePx).coerceIn(0f, 1f)
    }
}

/** [peek] is the sheet's peek height, navigation bar included. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberSheetReveal(sheet: SheetState, peek: Dp): SheetReveal {
    val density = LocalDensity.current
    return remember(sheet) { SheetReveal(sheet) }.apply {
        peekPx = with(density) { peek.toPx() }
        distancePx = with(density) { REVEAL_DISTANCE.toPx() }
    }
}
