package sk.couriermap.ui.courier

import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import sk.couriermap.data.dispatch.DispatchRepository
import sk.couriermap.model.Courier
import sk.couriermap.model.Outcome
import sk.couriermap.model.Stop
import sk.couriermap.model.StopResult
import sk.couriermap.model.Track
import sk.couriermap.ui.navigation.CourierRoute
import sk.couriermap.util.ApiTime
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException

data class StopCounts(val done: Int, val partial: Int, val failed: Int, val pending: Int, val unlocated: Int)

data class CourierMapUiState(
    val courierId: Long,
    val day: LocalDate,
    val courier: Courier? = null,
    val stops: List<Stop> = emptyList(),
    val track: Track? = null,
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: Throwable? = null,
    val selectedKey: String? = null,
) {
    val selected: Stop? get() = selectedKey?.let { key -> stops.firstOrNull { it.key == key } }

    val isToday: Boolean get() = day == ApiTime.today()

    val counts: StopCounts
        get() = StopCounts(
            done = stops.count { it.result == StopResult.DONE },
            partial = stops.count { it.result == StopResult.PARTIAL },
            failed = stops.count { it.result == StopResult.FAILED },
            pending = stops.count { it.result == StopResult.PENDING },
            unlocated = stops.count { it.gps == null },
        )

    val shipments: Int get() = stops.sumOf { it.shipments.size }

    val delivered: Int get() = stops.sumOf { stop -> stop.shipments.count { it.outcome == Outcome.DONE } }
}

class CourierMapViewModel(
    private val dispatch: DispatchRepository,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val route = savedState.toRoute<CourierRoute>()

    private val _state = MutableStateFlow(
        CourierMapUiState(courierId = route.courierId, day = LocalDate.parse(route.day)),
    )
    val state: StateFlow<CourierMapUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var liveJob: Job? = null
    private var loadedAt = 0L

    init {
        load()
    }

    fun setLive(on: Boolean) {
        liveJob?.cancel()
        if (!on) return
        liveJob = viewModelScope.launch {
            var wait = (loadedAt + LIVE_REFRESH_MS - SystemClock.elapsedRealtime()).coerceAtLeast(0)
            while (isActive) {
                delay(wait)
                if (_state.value.isToday && loadJob?.isActive != true) load(force = true, quiet = true)
                wait = LIVE_REFRESH_MS
            }
        }
    }

    fun select(key: String?) = _state.update { it.copy(selectedKey = key) }

    fun refresh() = load(force = true, refreshing = true)

    private fun load(force: Boolean = false, refreshing: Boolean = false, quiet: Boolean = false) {
        loadJob?.cancel()
        loadedAt = SystemClock.elapsedRealtime()
        val day = _state.value.day
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loading = !quiet, refreshing = refreshing, error = if (quiet) it.error else null) }
            try {
                val runs = dispatch.runs(day, route.depotId, force)
                val courier = dispatch.couriersOf(runs).firstOrNull { it.id == route.courierId }
                if (courier == null) {
                    _state.update {
                        it.copy(courier = null, stops = emptyList(), track = null, loading = false, refreshing = false, loaded = true)
                    }
                    return@launch
                }
                _state.update { it.copy(courier = courier) }

                val (stops, track) = coroutineScope {
                    val stops = async { attempt { dispatch.stops(courier.id, day, courier.runs, force) } }
                    val track = async { attempt { dispatch.track(courier.id, day, force) } }
                    stops.await() to track.await()
                }
                _state.update { current ->
                    val shown = stops.getOrDefault(current.stops)
                    current.copy(
                        stops = shown,
                        track = track.getOrDefault(current.track),
                        loading = false,
                        refreshing = false,
                        loaded = true,
                        error = stops.exceptionOrNull() ?: track.exceptionOrNull(),
                        selectedKey = current.selectedKey?.takeIf { key -> shown.any { it.key == key } },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, refreshing = false, error = e) }
            }
        }
    }

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private companion object {
        const val LIVE_REFRESH_MS = 60_000L
    }
}
