package sk.couriermap.ui.dispatch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import sk.couriermap.data.auth.AuthRepository
import sk.couriermap.model.Session
import sk.couriermap.model.SessionState

class DispatchViewModel(private val auth: AuthRepository) : ViewModel() {
    val session: StateFlow<Session?> = auth.state
        .map { (it as? SessionState.SignedIn)?.session }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), (auth.state.value as? SessionState.SignedIn)?.session)

    fun logout() {
        viewModelScope.launch { auth.logout() }
    }
}
