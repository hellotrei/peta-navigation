package id.peta.nav.feature.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.engine.NavGateState
import id.peta.nav.shared.engine.SessionEvent
import id.peta.nav.shared.engine.StoppedBy
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class ActiveTripViewModel(
    private val dispatchers: DispatcherProvider,
    private val clock: MonotonicClock,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val sessionStateMachine: WatchSessionStateMachine,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ActiveTripUiState.placeholder(sessionStore.state.value.preferences.locale),
    )
    val uiState: StateFlow<ActiveTripUiState> = _uiState.asStateFlow()

    private val _events = Channel<ActiveTripUiEvent>(Channel.BUFFERED)
    val events: Flow<ActiveTripUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { refresh() }
        }
        viewModelScope.launch(dispatchers.default) {
            sessionStateMachine.snapshot.collect { refresh() }
        }
    }

    fun onAction(action: ActiveTripUiAction) {
        when (action) {
            ActiveTripUiAction.NextStep -> nextStep()
            ActiveTripUiAction.TogglePause -> togglePause()
            ActiveTripUiAction.SimulateReroute -> requestReroute()
            ActiveTripUiAction.EndTrip -> endTrip()
        }
    }

    private fun refresh() {
        val store = sessionStore.state.value
        val active = store.activeDemo
        val locale = store.preferences.locale
        _uiState.value = if (active == null) {
            ActiveTripUiState.placeholder(locale)
        } else {
            activeTripUi(
                nav = active.nav,
                snapshot = sessionStateMachine.current(),
                locale = locale,
                stepIndex = active.stepIndex,
                stepCount = active.stepCount,
            )
        }
    }

    /** Advances one demo step; reaching the destination gate emits [ActiveTripUiEvent.ArrivalSummary]. */
    private fun nextStep() {
        val snapshot = sessionStateMachine.current()
        if (snapshot.state != WatchSessionState.NAVIGATING) return
        if (!sessionStore.advanceDemo()) return
        val nav = sessionStore.state.value.activeDemo?.nav ?: return
        val epoch = snapshot.connectionEpoch
        val updated = sessionStateMachine.dispatch(SessionEvent.NavigationUpdated(epoch, nav))
        logger.event(
            LogCategory.LIFECYCLE,
            "TRIP_STEP_ADVANCED",
            mapOf("seq" to nav.seq.toLong(), "gate" to (updated.navGate?.ordinal ?: -1).toLong()),
        )
        if (updated.navGate == NavGateState.AT_DESTINATION_GATE) {
            sessionStateMachine.dispatch(SessionEvent.Arrived(epoch, clock.nowMs()))
            emit(ActiveTripUiEvent.ArrivalSummary)
        }
    }

    private fun togglePause() {
        val snapshot = sessionStateMachine.current()
        val epoch = snapshot.connectionEpoch
        val now = clock.nowMs()
        when (snapshot.state) {
            WatchSessionState.NAVIGATING -> {
                sessionStateMachine.dispatch(SessionEvent.SessionPaused(epoch, now))
                logger.event(LogCategory.LIFECYCLE, "TRIP_PAUSED", mapOf("epoch" to epoch.toLong()))
            }
            WatchSessionState.SESSION_PAUSED -> {
                sessionStateMachine.dispatch(SessionEvent.SessionResumed(epoch, now))
                logger.event(LogCategory.LIFECYCLE, "TRIP_RESUMED", mapOf("epoch" to epoch.toLong()))
            }
            else -> Unit
        }
    }

    /** Duplicate taps while the gate reads [NavGateState.REROUTE_IN_FLIGHT] are dropped, never re-sent. */
    private fun requestReroute() {
        val snapshot = sessionStateMachine.current()
        val epoch = snapshot.connectionEpoch
        if (snapshot.navGate == NavGateState.REROUTE_IN_FLIGHT) {
            logger.event(LogCategory.LIFECYCLE, "TRIP_REROUTE_GUARDED", mapOf("epoch" to epoch.toLong()))
            return
        }
        val next = sessionStateMachine.dispatch(SessionEvent.RerouteRequested(epoch, clock.nowMs()))
        if (next.navGate == NavGateState.REROUTE_IN_FLIGHT) {
            logger.event(LogCategory.LIFECYCLE, "TRIP_REROUTE_REQUESTED", mapOf("epoch" to epoch.toLong()))
        }
    }

    private fun endTrip() {
        val snapshot = sessionStateMachine.current()
        sessionStateMachine.dispatch(
            SessionEvent.StopRequested(snapshot.connectionEpoch, StoppedBy.PHONE, clock.nowMs()),
        )
        sessionStore.stopDemo()
        logger.event(LogCategory.LIFECYCLE, "TRIP_STOPPED", mapOf("epoch" to snapshot.connectionEpoch.toLong()))
        emit(ActiveTripUiEvent.TripEnded)
    }

    private fun emit(event: ActiveTripUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
