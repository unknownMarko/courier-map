package sk.couriermap.data.auth

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import retrofit2.Response
import sk.couriermap.data.remote.ApiProvider
import sk.couriermap.data.remote.ApiCookieJar
import sk.couriermap.data.remote.LoginRequest
import sk.couriermap.data.session.SessionStore
import sk.couriermap.model.Session
import sk.couriermap.model.SessionState
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

sealed interface LoginError {
    data object NotConfigured : LoginError
    data object Unavailable : LoginError
    data object BadCredentials : LoginError
    data class Failed(val status: Int) : LoginError
    data object Unexpected : LoginError
    data class ProfileFailed(val status: Int) : LoginError
    data object NoAccess : LoginError
    data object NoDepot : LoginError
}

sealed interface LoginResult {
    data class Success(val session: Session) : LoginResult
    data class Failure(val error: LoginError) : LoginResult
}

class AuthRepository(
    private val apis: ApiProvider,
    private val store: SessionStore,
    private val cookieJar: ApiCookieJar,
    private val scope: CoroutineScope,
) {
    val state: StateFlow<SessionState> = store.session
        .map { if (it == null) SessionState.SignedOut else SessionState.SignedIn(it) }
        .stateIn(scope, SharingStarted.Eagerly, SessionState.Loading)

    val currentUserId: Long?
        get() = (state.value as? SessionState.SignedIn)?.session?.userId

    private var loggingOut: Job? = null

    suspend fun login(email: String, password: String): LoginResult = withContext(Dispatchers.IO) {
        val api = apis.current() ?: return@withContext LoginResult.Failure(LoginError.NotConfigured)
        loggingOut?.join()
        cookieJar.clear()

        val login = call { api.login(LoginRequest(email.trim(), password)) }
            ?: return@withContext LoginResult.Failure(LoginError.Unavailable)
        when {
            login.code() == 422 -> return@withContext LoginResult.Failure(LoginError.BadCredentials)
            !login.isSuccessful -> return@withContext LoginResult.Failure(LoginError.Failed(login.code()))
        }
        val userId = login.body()?.adminUserId
            ?: return@withContext LoginResult.Failure(LoginError.Unexpected)

        val profileResponse = call { api.adminUser(userId) }
            ?: return@withContext LoginResult.Failure(LoginError.Unavailable)
        if (!profileResponse.isSuccessful) {
            return@withContext LoginResult.Failure(LoginError.ProfileFailed(profileResponse.code()))
        }
        val profile = profileResponse.body()
            ?: return@withContext LoginResult.Failure(LoginError.Unexpected)

        val grant = profile.modulesActions.orEmpty().filterNotNull().firstOrNull {
            it.moduleId == DRIVERS_MAP_MODULE && it.actionCode == FULL_ACCESS
        }
        if (grant == null) {
            signOutRemotely()
            return@withContext LoginResult.Failure(LoginError.NoAccess)
        }
        val depotId = profile.config.field("depots_id")?.longOrNull?.takeIf { it > 0 }
        val depotScoped = grant.config.field("depot_scoped")?.booleanOrNull == true
        if (depotScoped && depotId == null) {
            signOutRemotely()
            return@withContext LoginResult.Failure(LoginError.NoDepot)
        }

        val session = Session(
            userId = userId,
            email = profile.email.text() ?: email.trim(),
            name = shortName(profile.name.text() ?: email.trim()),
            role = profile.roleName.text(),
            depot = profile.depotName.text(),
            depotId = depotId,
            depotScoped = depotScoped,
        )
        store.saveSession(session)
        LoginResult.Success(session)
    }

    suspend fun logout() {
        signOutRemotely()
        store.clear()
    }

    fun onUnauthorized(userId: Long) {
        if (currentUserId != userId) return
        scope.launch {
            cookieJar.clear()
            store.clear()
        }
    }

    private fun signOutRemotely() {
        loggingOut = scope.launch(Dispatchers.IO) {
            val api = apis.current() ?: return@launch
            call { api.logout() }
            cookieJar.clear()
        }
    }

    private suspend fun <T> call(block: suspend () -> Response<T>): Response<T>? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            null
        } catch (e: SerializationException) {
            null
        }

    private fun JsonElement?.field(name: String) =
        (this as? JsonObject)?.get(name)?.let { runCatching { it.jsonPrimitive }.getOrNull() }

    private fun String?.text(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun shortName(name: String): String =
        name.split(Regex("\\s+[-–]\\s+")).first().trim().ifEmpty { name }

    private companion object {
        const val DRIVERS_MAP_MODULE = 100900L
        const val FULL_ACCESS = 10L
    }
}
