package sk.couriermap.ui.map

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import sk.couriermap.BuildConfig
import sk.couriermap.ui.common.currentLocale
import java.util.concurrent.ConcurrentHashMap

object MapStyle {
    /** Slovakia as a whole, where the map opens before it knows what to show. */
    val Home = CameraPosition(center = Position(longitude = 19.6, latitude = 48.7), zoom = 7.0)

    /** Slovakia's extent, for fitting the whole country into the view. */
    val Slovakia = BoundingBox(west = 16.83, south = 47.73, east = 22.57, north = 49.61)

    /** The font the map server serves for labels, the one the basemap's own labels use. */
    val LabelFont = listOf("Noto Sans Medium")

    private val LABEL_LANGUAGES = setOf("sk", "cs", "en")
    private val cache = ConcurrentHashMap<String, BaseStyle>()

    /**
     * The basemap is black in both the light and the dark theme, so whatever the app draws on it must
     * read on a dark background: couriers take their lighter colours, outlines stay dark.
     */
    const val DARK = true

    /**
     * The bundled Protomaps style with labels in [language], pointed at the map server from MAP_URL.
     * Without a map server the map shows only the app's own layers.
     */
    fun load(context: Context, language: String): BaseStyle {
        val server = BuildConfig.MAP_URL
        if (server.isBlank()) return BaseStyle.Empty
        val lang = language.takeIf { it in LABEL_LANGUAGES } ?: "en"
        return cache.getOrPut(lang) {
            val json = context.assets.open("map/style-black.json").bufferedReader().use { it.readText() }
            BaseStyle.Json(
                json.replace("@MAP_URL@", server).replace("\"name:sk\"", "\"name:$lang\""),
            )
        }
    }
}

@Composable
fun rememberMapStyle(): BaseStyle {
    val context = LocalContext.current
    val language = currentLocale().language
    return remember(language) { MapStyle.load(context.applicationContext, language) }
}
