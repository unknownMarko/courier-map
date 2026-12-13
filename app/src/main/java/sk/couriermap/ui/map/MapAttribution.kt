package sk.couriermap.ui.map

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import org.maplibre.compose.map.LocalMapState
import org.maplibre.compose.overlay.AttributionLinks
import org.maplibre.compose.overlay.LocalViewportInsets
import org.maplibre.compose.overlay.MapOverlay
import org.maplibre.compose.overlay.MapOverlayScope
import org.maplibre.compose.overlay.attributions
import sk.couriermap.ui.theme.CourierMapTheme

/** Grey on either basemap: readable, but no louder than the map's own labels. */
private const val ATTRIBUTION_ALPHA = 0.55f

/**
 * The maps' only overlay: the basemap's attribution as small text in the bottom-right corner. The
 * OpenStreetMap licence wants it visible, but the library's default pill and the MapLibre logo beside
 * it take up more of a phone screen than they need.
 */
@Composable
fun MapOverlayScope.MapAttribution() {
    val style = LocalMapState.current?.style ?: return
    val color = (if (CourierMapTheme.dark) Color.White else Color.Black).copy(alpha = ATTRIBUTION_ALPHA)
    AttributionLinks(
        attributions = style.attributions(),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            // Clear of what the screen lays over the map, such as the courier sheet.
            .padding(LocalViewportInsets.current)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(MapOverlay.Spacing),
        textStyle = MaterialTheme.typography.labelSmall.copy(color = color),
        linkStyles = TextLinkStyles(SpanStyle(color = color)),
    )
}
