package sk.couriermap.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow
import sk.couriermap.data.auth.AuthRepository
import sk.couriermap.model.SessionState

class MainViewModel(auth: AuthRepository) : ViewModel() {
    val session: StateFlow<SessionState> = auth.state
}
