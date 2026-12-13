package sk.couriermap

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import sk.couriermap.data.auth.AuthRepository
import sk.couriermap.data.dispatch.DispatchRepository
import sk.couriermap.data.remote.ApiProvider
import sk.couriermap.data.remote.ApiCookieJar
import sk.couriermap.data.remote.ApiHttp
import sk.couriermap.data.remote.ApiSource
import sk.couriermap.data.session.SessionStore
import sk.couriermap.data.settings.SettingsStore
import sk.couriermap.model.SessionState

class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        isLenient = true
    }

    val settings = SettingsStore(context, defaultServerUrl = BuildConfig.API_URL, defaultMapUrl = BuildConfig.MAP_URL)

    private val sessionStore = SessionStore(context, json)
    private val cookieJar = ApiCookieJar(sessionStore, scope)

    private val http = ApiHttp.client(
        cookieJar = cookieJar,
        currentUserId = { auth.currentUserId },
        onUnauthorized = { auth.onUnauthorized(it) },
        debug = BuildConfig.DEBUG,
    )

    private val apis: ApiProvider = ApiProvider(settings.serverUrl, http, json)

    val auth = AuthRepository(apis, sessionStore, cookieJar, scope)

    val dispatch = DispatchRepository(ApiSource(apis, json))

    init {
        scope.launch {
            auth.state.collect { if (it is SessionState.SignedOut) dispatch.clear() }
        }
    }
}
