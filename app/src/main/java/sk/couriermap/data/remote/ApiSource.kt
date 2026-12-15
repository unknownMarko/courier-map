package sk.couriermap.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class ApiSource(private val apis: ApiProvider, private val json: Json) {

    suspend fun <T> list(
        path: String,
        serializer: KSerializer<T>,
        request: suspend Api.() -> Response<JsonElement>,
    ): List<T> {
        val body = fetch(path, request)
        return withContext(Dispatchers.Default) { rowsOf(body, serializer) }
    }

    private suspend fun fetch(path: String, request: suspend Api.() -> Response<JsonElement>): JsonElement {
        val api = apis.current() ?: throw ApiException.NotConfigured()
        val response = try {
            api.request()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw ApiException.Unavailable(path)
        }
        return when {
            response.code() == 401 -> throw ApiException.Unauthorized(path)
            response.code() == 403 -> throw ApiException.Forbidden(path)
            !response.isSuccessful -> throw ApiException.Http(path, response.code(), errorMessage(response))
            else -> response.body() ?: JsonNull
        }
    }

    private fun <T> rowsOf(body: JsonElement, serializer: KSerializer<T>): List<T> {
        val rows = when (body) {
            is JsonArray -> body
            is JsonObject -> body["data"] as? JsonArray
            else -> null
        } ?: return emptyList()
        return rows.mapNotNull { runCatching { json.decodeFromJsonElement(serializer, it) }.getOrNull() }
    }

    private fun errorMessage(response: Response<*>): String? = runCatching {
        val body = response.errorBody()?.string() ?: return null
        (json.parseToJsonElement(body) as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull
    }.getOrNull()
}
