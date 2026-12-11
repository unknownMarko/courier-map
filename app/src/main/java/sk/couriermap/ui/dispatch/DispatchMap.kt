package sk.couriermap.ui.dispatch

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.spatialk.geojson.BoundingBox
import sk.couriermap.model.GeoPoint
import sk.couriermap.ui.map.MapAttribution
import sk.couriermap.ui.map.MapStyle
import sk.couriermap.ui.map.rememberMapStyle

/** How far around a depot the map frames, in degrees: roughly the area its couriers drive. */
private const val DEPOT_SPAN_LNG = 1.1
private const val DEPOT_SPAN_LAT = 0.7

/** The framing key for all depots, which shows the whole country. */
private const val ALL = "all"

/**
 * The dispatch overview map, framed on the depot's area or, for all depots, on Slovakia.
 *
 * The camera moves only when the depot changes and [ready] says where it is, so after recreation it
 * stays where the user left it.
 */
@Composable
fun DispatchMap(
    center: GeoPoint?,
    ready: Boolean,
    modifier: Modifier = Modifier,
    viewportInsets: PaddingValues = PaddingValues(0.dp),
) {
    val mapState = rememberMapState(baseStyle = rememberMapStyle(), initialCameraPosition = MapStyle.Home) {}

    val target = center?.let { "${it.lat},${it.lng}" } ?: ALL
    var framed by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(mapState, target, ready) {
        if (!ready || framed == target) return@LaunchedEffect
        val box = center?.let(::areaAround) ?: MapStyle.Slovakia
        if (framed == null) mapState.fitCameraToBounds(box) else mapState.animateCameraToBounds(box)
        framed = target
    }

    MaplibreMap(modifier = modifier, state = mapState, viewportInsets = viewportInsets) { MapAttribution() }
}

private fun areaAround(center: GeoPoint) = BoundingBox(
    west = center.lng - DEPOT_SPAN_LNG / 2,
    south = center.lat - DEPOT_SPAN_LAT / 2,
    east = center.lng + DEPOT_SPAN_LNG / 2,
    north = center.lat + DEPOT_SPAN_LAT / 2,
)
