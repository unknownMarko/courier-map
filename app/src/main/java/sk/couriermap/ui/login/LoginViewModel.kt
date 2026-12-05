package sk.couriermap.ui.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import sk.couriermap.data.auth.AuthRepository
import sk.couriermap.data.auth.LoginError
import sk.couriermap.data.auth.LoginResult

data class LoginUiState(
    val submitting: Boolean = false,
    val error: LoginError? = null,
)

class LoginViewModel(private val auth: AuthRepository, val server: String) : ViewModel() {
    val email = TextFieldState()
    val password = TextFieldState()

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            snapshotFlow { email.text.toString() to password.text.toString() }
                .drop(1)
                .collect { _state.update { it.copy(error = null) } }
        }
    }

    fun canSubmit(): Boolean =
        !_state.value.submitting && email.text.isNotBlank() && password.text.isNotEmpty()

    fun submit() {
        if (!canSubmit()) return
        val login = email.text.toString()
        val secret = password.text.toString()
        _state.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch {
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
