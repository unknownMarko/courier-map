package sk.couriermap.ui.map

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import sk.couriermap.ui.common.currentLocale
import sk.couriermap.ui.theme.CourierMapTheme
import java.util.concurrent.ConcurrentHashMap

val LocalMapUrl = staticCompositionLocalOf { "" }

object MapStyle {
    val Home = CameraPosition(center = Position(longitude = 19.6, latitude = 48.7), zoom = 7.0)

    val Slovakia = BoundingBox(west = 16.83, south = 47.73, east = 22.57, north = 49.61)

    val LabelFont = listOf("Noto Sans Medium")

    private val LABEL_LANGUAGES = setOf("sk", "cs", "en")
    private val cache = ConcurrentHashMap<String, BaseStyle>()

    fun load(context: Context, server: String, dark: Boolean, language: String): BaseStyle {
        if (server.isBlank()) return BaseStyle.Empty
        val lang = language.takeIf { it in LABEL_LANGUAGES } ?: "en"
        val flavor = if (dark) "black" else "light"
        return cache.getOrPut("$server/$flavor/$lang") {
            val json = context.assets.open("map/style-$flavor.json").bufferedReader().use { it.readText() }
            BaseStyle.Json(
                json.replace("@MAP_URL@", server).replace("\"name:sk\"", "\"name:$lang\""),
            )
        }
    }
}

@Composable
fun rememberMapStyle(): BaseStyle {
    val context = LocalContext.current
    val server = LocalMapUrl.current
    val dark = CourierMapTheme.dark
    val language = currentLocale().language
    return remember(server, dark, language) { MapStyle.load(context.applicationContext, server, dark, language) }
}
