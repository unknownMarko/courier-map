package sk.couriermap.data.remote

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient

/** The API of the server currently in the settings; built again only when the server changes. */
class ApiProvider(
    private val serverUrl: Flow<String>,
    private val client: OkHttpClient,
    private val json: Json,
) {
    @Volatile
    private var cached: Pair<String, Api>? = null

    /** Null when no server is set or its address is not a web address. */
    suspend fun current(): Api? {
        val url = serverUrl.first()
        if (url.isBlank()) return null
        cached?.let { (cachedUrl, api) -> if (cachedUrl == url) return api }
        val api = runCatching { ApiHttp.api(url, client, json) }.getOrNull() ?: return null
        cached = url to api
        return api
    }
}

/**
 * The server base URL for what the user typed: https:// when no scheme is given, no trailing slash.
 * Null when it is not an http(s) address or carries a query or fragment.
 */
fun normalizeServerUrl(input: String): String? {
    val text = input.trim().trimEnd('/')
    if (text.isEmpty()) return null
    val url = (if ("://" in text) text else "https://$text").toHttpUrlOrNull() ?: return null
    if (url.query != null || url.fragment != null) return null
    return url.toString().trimEnd('/')
}
