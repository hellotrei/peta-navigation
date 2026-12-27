package id.peta.nav.feature.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ActiveTripRoute
import id.peta.nav.navigation.DisclosureRoute
import id.peta.nav.shared.engine.SessionEvent
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.model.DemoRouteCatalog
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TripStartViewModel(
    private val dispatchers: DispatcherProvider,
    private val clock: MonotonicClock,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val sessionStateMachine: WatchSessionStateMachine,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TripStartUiState.placeholder(sessionStore.state.value.preferences.locale),
    )
    val uiState: StateFlow<TripStartUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                val locale = state.preferences.locale
                if (locale != _uiState.value.locale) {
                    _uiState.update { it.copy(locale = locale) }
                }
            }
        }
    }

    fun onAction(action: TripStartUiAction) {
        when (action) {
            is TripStartUiAction.SelectMode -> selectMode(action.mode)
            TripStartUiAction.OpenMapsHandoff -> {
                logger.event(LogCategory.LIFECYCLE, "TRIP_MAPS_HANDOFF", mapOf("mono_ms" to clock.nowMs()))
                // ponytail: handoff lands on the mirroring screen; real Maps intent lands with the mirroring service
                navigator.navigate(
                    if (sessionStore.state.value.readiness.notificationAccess) {
                        ActiveTripRoute
                    } else {
                        DisclosureRoute
                    },
                )
            }
            is TripStartUiAction.StartRoute -> startRoute(action.routeId)
        }
    }

    private fun selectMode(mode: VehicleMode) {
        _uiState.update { it.copy(selectedMode = mode) }
        logger.event(
            LogCategory.LIFECYCLE,
            "TRIP_MODE_SELECTED",
            mapOf("mode" to mode.ordinal.toLong()),
        )
    }

    /** Starts the demo trip: watch session reaches NAVIGATING before the active screen opens. */
    private fun startRoute(routeId: String) {
        if (DemoRouteCatalog.find(routeId) == null) return
        if (!sessionStore.startDemo(routeId)) return
        val nav = sessionStore.state.value.activeDemo?.nav ?: return
        val now = clock.nowMs()
        var snapshot = sessionStateMachine.current()
        if (snapshot.state !in ACTIVE_STATES) {
            snapshot = sessionStateMachine.dispatch(SessionEvent.TransportConnected(now))
            snapshot = sessionStateMachine.dispatch(SessionEvent.HandshakeAck(snapshot.connectionEpoch, now))
            snapshot = sessionStateMachine.dispatch(SessionEvent.SessionStarted(snapshot.connectionEpoch, now))
        }
        val navigating = sessionStateMachine.dispatch(
            SessionEvent.NavigationUpdated(snapshot.connectionEpoch, nav),
        )
        logger.event(
            LogCategory.LIFECYCLE,
            "TRIP_STARTED",
            mapOf(
                "mode" to _uiState.value.selectedMode.ordinal.toLong(),
                "session_state" to navigating.state.ordinal.toLong(),
                "steps" to (sessionStore.state.value.activeDemo?.stepCount ?: 0).toLong(),
            ),
        )
        navigator.navigate(ActiveTripRoute)
    }

    private companion object {
        val ACTIVE_STATES = setOf(
            WatchSessionState.SESSION_STARTED,
            WatchSessionState.NAVIGATING,
            WatchSessionState.SESSION_PAUSED,
        )
    }
}
