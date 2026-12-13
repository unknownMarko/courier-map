package sk.couriermap.ui.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import sk.couriermap.BuildConfig
import sk.couriermap.data.auth.AuthRepository
import sk.couriermap.data.auth.LoginError
import sk.couriermap.data.auth.LoginResult
import sk.couriermap.data.remote.normalizeServerUrl
import sk.couriermap.data.settings.SettingsStore

data class LoginUiState(
    val submitting: Boolean = false,
    val error: LoginError? = null,
)

data class ServerCheck(val api: Boolean, val map: Boolean) {
    val valid: Boolean get() = api && map
}

class LoginViewModel(private val auth: AuthRepository, private val settings: SettingsStore) : ViewModel() {
    val email = TextFieldState(BuildConfig.LOGIN_EMAIL)
    val password = TextFieldState(BuildConfig.LOGIN_PASSWORD)

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    val server: StateFlow<String?> = settings.serverUrl.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val mapServer: StateFlow<String?> = settings.mapUrl.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private var savingServer: Job? = null

    init {
        viewModelScope.launch {
            snapshotFlow { email.text.toString() to password.text.toString() }
                .drop(1)
                .collect { _state.update { it.copy(error = null) } }
        }
    }

    fun canSubmit(): Boolean =
        !_state.value.submitting && email.text.isNotBlank() && password.text.isNotEmpty()

    fun changeServers(api: String, map: String): ServerCheck {
        val apiUrl = normalizeServerUrl(api)
        val mapUrl = normalizeServerUrl(map)
        if (apiUrl == null || mapUrl == null) return ServerCheck(api = apiUrl != null, map = mapUrl != null)
        _state.update { it.copy(error = null) }
        savingServer = viewModelScope.launch {
            settings.saveServerUrl(apiUrl)
            settings.saveMapUrl(mapUrl)
        }
        return ServerCheck(api = true, map = true)
    }

    fun submit() {
        if (!canSubmit()) return
        val login = email.text.toString()
        val secret = password.text.toString()
        _state.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch {
            savingServer?.join()
            when (val result = auth.login(login, secret)) {
                is LoginResult.Success -> {
                    password.clearText()
                    _state.update { it.copy(submitting = false) }
                }
                is LoginResult.Failure -> _state.update { it.copy(submitting = false, error = result.error) }
            }
        }
    }
}
