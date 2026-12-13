package sk.couriermap.ui.courier

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.UiComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.expressions.dsl.case
import org.maplibre.compose.expressions.dsl.condition
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.convertToString
import org.maplibre.compose.expressions.dsl.eq
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.interpolate
import org.maplibre.compose.expressions.dsl.linear
import org.maplibre.compose.expressions.dsl.switch
import org.maplibre.compose.expressions.dsl.zoom
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.DpPadding
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.Feature.Companion.getStringProperty
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.MultiLineString
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position
import sk.couriermap.model.GeoPoint
import sk.couriermap.model.Stop
import sk.couriermap.model.Track
import sk.couriermap.ui.map.MapAttribution
import sk.couriermap.ui.map.MapCurtain
import sk.couriermap.ui.map.MapStyle
import sk.couriermap.ui.map.rememberMapStyle
import sk.couriermap.ui.theme.CourierMapTheme

/** Stop colours, the same in light and dark mode. */
private object MapColors {
    val done = Color(0xFF059669)
    val partial = Color(0xFFD97706)
    val failed = Color(0xFFDC2626)
    val pending = Color(0xFF94A3B8)
    val selected = Color(0xFF65A30D)
    val stroke = Color.White
}

private val FONT = const(MapStyle.LabelFont)
private val FIT_PADDING = DpPadding(left = 48.dp, top = 48.dp, right = 48.dp, bottom = 48.dp)

/** Smallest area the camera fits to, in degrees, so one stop does not zoom in to street level. */
private const val MIN_SPAN = 0.01

/**
 * The courier's day on a map: the GPS track with dashed gaps where the signal broke off, the stops
 * coloured by result and numbered in visit order, and the last known position.
 *
 * The camera fits everything once the first data arrives, and again each time [fitSignal] grows.
 */
@Composable
@UiComposable
fun CourierMap(
    stops: List<Stop>,
    track: Track?,
    color: Color,
    selectedKey: String?,
    onSelect: (String?) -> Unit,
    fitSignal: Int,
    modifier: Modifier = Modifier,
    viewportInsets: PaddingValues = PaddingValues(0.dp),
) {
    val currentOnSelect by rememberUpdatedState(onSelect)
    // The casing parts the track from the roads beneath it, in the basemap's own black or white.
    val halo = if (CourierMapTheme.dark) Color(0xFF0A0A0A) else Color.White

    val stopData = remember(stops) { GeoJsonData.Features(stopFeatures(stops)) }
    val trackData = remember(track) { GeoJsonData.Features(trackFeatures(track)) }
    val gapData = remember(track) { GeoJsonData.Features(gapFeatures(track)) }
    val positionData = remember(track) { GeoJsonData.Features(positionFeatures(track)) }

    val mapState = rememberMapState(baseStyle = rememberMapStyle(), initialCameraPosition = MapStyle.Home) {
        val trackSource = rememberGeoJsonSource(trackData)
        val gapSource = rememberGeoJsonSource(gapData)
        val stopSource = rememberGeoJsonSource(stopData)
        val positionSource = rememberGeoJsonSource(positionData)

        LineLayer(
            id = "track-gaps",
            source = gapSource,
            color = const(color),
            width = const(2.dp),
            opacity = const(0.85f),
            dasharray = const(listOf(2, 2)),
        )
        LineLayer(
            id = "track-casing",
            source = trackSource,
            color = const(halo),
            width = const(7.dp),
            cap = const(LineCap.Round),
            join = const(LineJoin.Round),
        )
        LineLayer(
            id = "track",
            source = trackSource,
            color = const(color),
            width = const(3.dp),
            cap = const(LineCap.Round),
            join = const(LineJoin.Round),
        )

        CircleLayer(
            id = "stop-selected",
            source = stopSource,
            filter = feature["key"] eq const(selectedKey.orEmpty()),
            radius = interpolate(
                linear(),
                zoom(),
                7 to const(8.dp),
                10 to numbered(10.5, 11.5),
                12 to numbered(12.0, 14.0),
                16 to numbered(15.0, 17.0),
            ),
            color = const(MapColors.selected),
            opacity = const(0.25f),
            strokeColor = const(MapColors.selected),
            strokeWidth = const(2.dp),
        )
        val resultColor = switch(
            feature["result"],
            case("done", const(MapColors.done)),
            case("partial", const(MapColors.partial)),
            case("failed", const(MapColors.failed)),
            fallback = const(MapColors.pending),
        )
        val precise = feature["precise"] eq const(true)
        CircleLayer(
            id = "stops",
            source = stopSource,
            radius = interpolate(
                linear(),
                zoom(),
                7 to const(3.5.dp),
                10 to numbered(5.5, 6.5),
                12 to numbered(7.0, 9.0),
                16 to numbered(10.0, 12.0),
            ),
            // A precise address is a filled dot; an approximate one is a ring, as on the web map.
            color = switch(condition(precise, resultColor), fallback = const(MapColors.stroke)),
            opacity = const(0.85f),
            strokeColor = switch(condition(precise, const(MapColors.stroke)), fallback = resultColor),
            strokeWidth = switch(condition(precise, const(1.5.dp)), fallback = const(2.5.dp)),
            hitPadding = 12.dp,
            onClick = { features ->
                features.firstNotNullOfOrNull { it.getStringProperty("key") }?.let(currentOnSelect)
                ClickResult.Consume
            },
        )
        SymbolLayer(
            id = "stop-order",
            source = stopSource,
            minZoom = 10f,
            filter = feature.has("order"),
            textField = feature["order"].convertToString(),
            textFont = FONT,
            textSize = interpolate(linear(), zoom(), 10 to const(8.sp), 12 to const(10.sp), 16 to const(12.sp)),
            textColor = switch(condition(precise, const(MapColors.stroke)), fallback = resultColor),
            textAllowOverlap = const(true),
            textIgnorePlacement = const(true),
        )

        CircleLayer(
            id = "position-halo",
            source = positionSource,
            radius = const(15.dp),
            color = const(color),
            opacity = const(0.18f),
        )
        CircleLayer(
            id = "position",
            source = positionSource,
            radius = const(9.dp),
            color = const(color),
            strokeColor = const(MapColors.stroke),
            strokeWidth = const(2.dp),
        )
    }

    var fitted by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(mapState, fitSignal) {
        if (fitSignal <= fitted) return@LaunchedEffect
        val box = boundsOf(stops, track) ?: return@LaunchedEffect
        val fit = CameraFit(fitPadding = FIT_PADDING)
        if (fitted == 0) mapState.fitCameraToBounds(box, fit) else mapState.animateCameraToBounds(box, fit)
        fitted = fitSignal
    }

    MaplibreMap(
        modifier = modifier,
        state = mapState,
        viewportInsets = viewportInsets,
        interactions = remember {
            MapInteractions {
                callbacks {
                    click {
                        onUnhandled {
                            currentOnSelect(null)
                            ClickResult.Pass
                        }
                    }
                }
            }
        },
    ) {
        MapCurtain()
        MapAttribution()
    }
}

/** A stop's radius: numbered stops are a little larger so the number fits inside. */
private fun numbered(plain: Double, withOrder: Double) =
    switch(condition(feature.has("order"), const(withOrder.dp)), fallback = const(plain.dp))

private fun GeoPoint.position() = Position(longitude = lng, latitude = lat)

private fun stopFeatures(stops: List<Stop>): FeatureCollection<Point, JsonObject> =
    FeatureCollection(
        stops.mapNotNull { stop ->
            val gps = stop.gps ?: return@mapNotNull null
            Feature(
                geometry = Point(gps.position()),
                properties = buildJsonObject {
                    put("key", stop.key)
                    put("result", stop.result.name.lowercase())
                    put("precise", stop.precise)
                    stop.order?.let { put("order", it) }
                },
            )
        },
    )

private fun trackFeatures(track: Track?): FeatureCollection<MultiLineString, JsonObject?> =
    FeatureCollection(
        listOfNotNull(
            track?.let { Feature(MultiLineString(it.segments.map { segment -> segment.map { p -> p.position() } }), null) },
        ),
    )

/** Straight dashed lines across the breaks between track segments. */
private fun gapFeatures(track: Track?): FeatureCollection<MultiLineString, JsonObject?> {
    val gaps = track?.segments.orEmpty().zipWithNext { a, b -> listOf(a.last().position(), b.first().position()) }
    return FeatureCollection(listOfNotNull(gaps.takeIf { it.isNotEmpty() }?.let { Feature(MultiLineString(it), null) }))
}

private fun positionFeatures(track: Track?): FeatureCollection<Point, JsonObject?> =
    FeatureCollection(listOfNotNull(track?.last?.let { Feature(Point(it.position()), null) }))

private fun boundsOf(stops: List<Stop>, track: Track?): BoundingBox? {
    val points = stops.mapNotNull { it.gps } + track?.segments.orEmpty().flatten()
    if (points.isEmpty()) return null
    val west = points.minOf { it.lng }
    val east = points.maxOf { it.lng }
    val south = points.minOf { it.lat }
    val north = points.maxOf { it.lat }
    val padLng = ((MIN_SPAN - (east - west)) / 2).coerceAtLeast(0.0)
    val padLat = ((MIN_SPAN - (north - south)) / 2).coerceAtLeast(0.0)
    return BoundingBox(west = west - padLng, south = south - padLat, east = east + padLng, north = north + padLat)
}
