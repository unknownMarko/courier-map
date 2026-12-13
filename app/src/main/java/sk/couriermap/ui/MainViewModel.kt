package sk.couriermap.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import sk.couriermap.data.auth.AuthRepository
import sk.couriermap.data.settings.SettingsStore
import sk.couriermap.model.SessionState
import sk.couriermap.model.ThemeMode

class MainViewModel(auth: AuthRepository, settings: SettingsStore) : ViewModel() {
    val session: StateFlow<SessionState> = auth.state

    val theme: StateFlow<ThemeMode?> = settings.theme.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val mapUrl: StateFlow<String?> = settings.mapUrl.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
