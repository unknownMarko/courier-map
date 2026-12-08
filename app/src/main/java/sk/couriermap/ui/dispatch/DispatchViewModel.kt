package sk.couriermap.ui.dispatch

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import sk.couriermap.data.auth.AuthRepository
import sk.couriermap.data.dispatch.DispatchRepository
import sk.couriermap.data.settings.SettingsStore
import sk.couriermap.model.Courier
import sk.couriermap.model.Depot
import sk.couriermap.model.GeoPoint
import sk.couriermap.model.Session
import sk.couriermap.model.SessionState
import sk.couriermap.util.ApiTime
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException

data class DispatchUiState(
    val session: Session? = null,
    val depots: List<Depot> = emptyList(),
    val depotId: Long? = null,
    val depotLocked: Boolean = false,
    /** Where an account limited to its own depot works; such accounts do not load the depot list. */
    val lockedCenter: GeoPoint? = null,
    val day: LocalDate = ApiTime.lastWorkday(),
    val couriers: List<Courier> = emptyList(),
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: Throwable? = null,
) {
    val depotName: String?
        get() = depots.firstOrNull { it.id == depotId }?.name ?: session?.depot?.takeIf { depotLocked }

    /** Where the map centres: the chosen depot, or null for all depots. */
    val depotCenter: GeoPoint?
        get() = lockedCenter ?: depots.firstOrNull { it.id == depotId }?.center

    /** Whether [depotCenter] is final: other accounts learn where their depot is from the depot list. */
    val depotKnown: Boolean
        get() = depotLocked || depots.isNotEmpty()

    val isToday: Boolean get() = day == ApiTime.today()

    val totalKm: Double get() = couriers.sumOf { it.km }
}

class DispatchViewModel(
    private val auth: AuthRepository,
    private val dispatch: DispatchRepository,
    private val settings: SettingsStore,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val session = (auth.state.value as? SessionState.SignedIn)?.session
    private val lockedDepot = session?.depotId?.takeIf { session.depotScoped }

    private val _state = MutableStateFlow(
        DispatchUiState(
            session = session,
            depotId = lockedDepot,
            depotLocked = lockedDepot != null,
            lockedCenter = session?.depot?.takeIf { lockedDepot != null }?.let { dispatch.depotCenter(it) },
            day = savedState.get<String>(DAY)?.let(LocalDate::parse) ?: ApiTime.lastWorkday(),
        ),
    )
    val state: StateFlow<DispatchUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            if (lockedDepot == null) {
                _state.update { it.copy(depotId = settings.savedDepotId()) }
                loadDepots()
            }
            load()
        }
        viewModelScope.launch {
            while (isActive) {
                delay(LIVE_REFRESH_MS)
                if (_state.value.isToday && loadJob?.isActive != true) load(force = true, quiet = true)
            }
        }
    }

    fun selectDepot(id: Long?) {
        if (lockedDepot != null || id == _state.value.depotId) return
        _state.update { it.copy(depotId = id, couriers = emptyList(), loaded = false) }
        viewModelScope.launch { settings.saveDepotId(id) }
        load()
    }

    fun selectDay(day: LocalDate) {
        val target = minOf(day, ApiTime.today())
        if (target == _state.value.day) return
        savedState[DAY] = target.toString()
        _state.update { it.copy(day = target, couriers = emptyList(), loaded = false) }
        load()
    }

    fun previousDay() = selectDay(_state.value.day.minusDays(1))

    fun nextDay() = selectDay(_state.value.day.plusDays(1))

    fun refresh() {
        if (lockedDepot == null && _state.value.depots.isEmpty()) viewModelScope.launch { loadDepots() }
        load(force = true, refreshing = true)
    }

    fun logout() {
        viewModelScope.launch { auth.logout() }
    }

    private suspend fun loadDepots() {
        try {
            val depots = dispatch.depots()
            _state.update { current ->
                val valid = current.depotId == null || depots.any { it.id == current.depotId }
                current.copy(depots = depots, depotId = if (valid) current.depotId else null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(error = e) }
        }
    }

    private fun load(force: Boolean = false, refreshing: Boolean = false, quiet: Boolean = false) {
        loadJob?.cancel()
        val day = _state.value.day
        val depotId = _state.value.depotId
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loading = !quiet, refreshing = refreshing, error = if (quiet) it.error else null) }
            try {
                val runs = dispatch.runs(day, depotId, force)
                _state.update {
                    it.copy(couriers = dispatch.couriersOf(runs), loading = false, refreshing = false, loaded = true, error = null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, refreshing = false, error = e) }
            }
        }
    }

    private companion object {
        const val DAY = "day"
        const val LIVE_REFRESH_MS = 60_000L
    }
}
