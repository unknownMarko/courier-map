package sk.couriermap.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.maplibre.compose.map.LocalMapState
import org.maplibre.compose.map.MapEvent
import org.maplibre.compose.overlay.MapOverlayScope
import kotlin.time.Duration.Companion.seconds

/** Long enough for a slow first frame; should the event never come, the map shows after this anyway. */
private val CURTAIN_TIMEOUT = 20.seconds

/**
 * The theme's background over the map until the map draws its first frame. Its surface is plain black
 * until then, which would flash across a light screen for the seconds the map takes to start.
 */
@Composable
fun MapOverlayScope.MapCurtain() {
    val mapState = LocalMapState.current ?: return
    var drawn by remember(mapState) { mutableStateOf(false) }
    LaunchedEffect(mapState) {
        withTimeoutOrNull(CURTAIN_TIMEOUT) { mapState.events.first { it is MapEvent.FrameRendered } }
        drawn = true
    }
    if (!drawn) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
}
