package sk.couriermap.ui.dispatch

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.UiComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.convertToColor
import org.maplibre.compose.expressions.dsl.convertToString
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.textOffset
import org.maplibre.compose.expressions.value.SymbolAnchor
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.Feature.Companion.getStringProperty
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position
import sk.couriermap.model.Courier
import sk.couriermap.model.GeoPoint
import sk.couriermap.model.LastPosition
import sk.couriermap.ui.map.MapAttribution
import sk.couriermap.ui.map.MapCurtain
import sk.couriermap.ui.map.MapStyle
import sk.couriermap.ui.map.rememberMapStyle
import sk.couriermap.ui.theme.CourierMapTheme
import sk.couriermap.ui.theme.courierColor

/** How far around a depot the map frames, in degrees: roughly the area its couriers drive. */
private const val DEPOT_SPAN_LNG = 1.1
private const val DEPOT_SPAN_LAT = 0.7

/** The framing key for all depots, which shows the whole country. */
private const val ALL = "all"

/** The couriers' names, under their dots. */
private val FONT = const(MapStyle.LabelFont)

/** The outline around a courier's dot, as on the courier's own map. */
private val STROKE = Color.White

/** A courier's name and the halo behind it, which takes the basemap's own black or white. */
private val NAME_DARK = Color(0xFF0A0A0A)
private val NAME_LIGHT = Color.White

/**
 * The dispatch overview map, framed on the depot's area or, for all depots, on Slovakia, with each
 * courier that has a position as a dot in their colour, named underneath. Tapping a dot opens that
 * courier's day.
 *
 * The camera moves only when the depot changes and [ready] says where it is, so after recreation it
 * stays where the user left it.
 */
@Composable
@UiComposable
fun DispatchMap(
    center: GeoPoint?,
    ready: Boolean,
    couriers: List<Courier>,
    positions: Map<Long, LastPosition>,
    onOpenCourier: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewportInsets: PaddingValues = PaddingValues(0.dp),
) {
    val currentOnOpen by rememberUpdatedState(onOpenCourier)
    val dark = CourierMapTheme.dark
    val courierData = remember(couriers, positions, dark) {
        GeoJsonData.Features(courierFeatures(couriers, positions, dark))
    }

    val mapState = rememberMapState(baseStyle = rememberMapStyle(), initialCameraPosition = MapStyle.Home) {
        val source = rememberGeoJsonSource(courierData)
        val color = feature["color"].convertToColor()
        CircleLayer(id = "courier-halo", source = source, radius = const(13.dp), color = color, opacity = const(0.22f))
        CircleLayer(
            id = "couriers",
            source = source,
            radius = const(7.dp),
            color = color,
            strokeColor = const(STROKE),
            strokeWidth = const(2.dp),
            hitPadding = 12.dp,
            onClick = { features ->
                features.firstNotNullOfOrNull { it.getStringProperty("id")?.toLongOrNull() }?.let(currentOnOpen)
                ClickResult.Consume
            },
        )
        SymbolLayer(
            id = "courier-names",
            source = source,
            textField = feature["name"].convertToString(),
            textFont = FONT,
            textSize = const(12.sp),
            textColor = const(if (dark) NAME_LIGHT else NAME_DARK),
            textHaloColor = const(if (dark) NAME_DARK else NAME_LIGHT),
            textHaloWidth = const(1.5.dp),
            textAnchor = const(SymbolAnchor.Top),
            textOffset = textOffset(0.em, 1.1.em),
        )
    }

    val target = center?.let { "${it.lat},${it.lng}" } ?: ALL
    var framed by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(mapState, target, ready) {
        if (!ready || framed == target) return@LaunchedEffect
        val box = center?.let(::areaAround) ?: MapStyle.Slovakia
        if (framed == null) mapState.fitCameraToBounds(box) else mapState.animateCameraToBounds(box)
        framed = target
    }

    MaplibreMap(modifier = modifier, state = mapState, viewportInsets = viewportInsets) {
        MapCurtain()
        MapAttribution()
    }
}

/** One point per placed courier, carrying what the layers draw: their id, name and map colour. */
private fun courierFeatures(
    couriers: List<Courier>,
    positions: Map<Long, LastPosition>,
    dark: Boolean,
): FeatureCollection<Point, JsonObject> = FeatureCollection(
    couriers.mapNotNull { courier ->
        val position = positions[courier.id] ?: return@mapNotNull null
        val color = courierColor(courier.colorIndex, dark).toArgb() and 0xFFFFFF
        Feature(
            geometry = Point(Position(longitude = position.point.lng, latitude = position.point.lat)),
            properties = buildJsonObject {
                put("id", courier.id.toString())
                put("name", courier.name.orEmpty())
                put("color", "#%06X".format(color))
            },
        )
    },
)

private fun areaAround(center: GeoPoint) = BoundingBox(
    west = center.lng - DEPOT_SPAN_LNG / 2,
    south = center.lat - DEPOT_SPAN_LAT / 2,
    east = center.lng + DEPOT_SPAN_LNG / 2,
    north = center.lat + DEPOT_SPAN_LAT / 2,
)
