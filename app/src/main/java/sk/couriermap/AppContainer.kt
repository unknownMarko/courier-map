package sk.couriermap

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import sk.couriermap.data.auth.AuthRepository
import sk.couriermap.data.remote.Api
import sk.couriermap.data.remote.ApiCookieJar
import sk.couriermap.data.remote.ApiHttp
import sk.couriermap.data.session.SessionStore

class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        isLenient = true
    }

    val serverUrl: String = BuildConfig.API_URL

    private val sessionStore = SessionStore(context, json)
    private val cookieJar = ApiCookieJar(sessionStore, scope)

    private val http = ApiHttp.client(
        cookieJar = cookieJar,
        currentUserId = { auth.currentUserId },
        onUnauthorized = { auth.onUnauthorized(it) },
        debug = BuildConfig.DEBUG,
    )

    private val api: Api? = serverUrl.takeIf { it.isNotBlank() }?.let { ApiHttp.api(it, http, json) }

    val auth = AuthRepository(api, sessionStore, cookieJar, scope)
}
