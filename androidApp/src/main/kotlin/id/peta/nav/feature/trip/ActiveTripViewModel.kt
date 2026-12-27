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

    private var reconnectActive: Boolean = false
    private var reconnectAttempt: Int = 0
    private var lastAttemptMonoMs: Long = 0L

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
            ActiveTripUiAction.SimulateLinkDrop -> simulateLinkDrop()
            ActiveTripUiAction.RetryReconnect -> retryReconnect()
            ActiveTripUiAction.SimulateWatchStop -> onWatchCommand(
                epoch = sessionStateMachine.current().connectionEpoch,
                command = WatchCommand.STOP_NAVIGATION,
            )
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
                reconnect = reconnectUi(),
            )
        }
    }

    private fun reconnectUi(): ActiveTripReconnectUi = if (!reconnectActive) {
        ActiveTripReconnectUi()
    } else {
        ActiveTripReconnectUi(
            active = true,
            attempt = reconnectAttempt,
            retryInMs = ReconnectBackoff.delayMs(reconnectAttempt),
        )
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
        clearReconnect()
        sessionStore.finishDemo(StoppedBy.PHONE)
        logger.event(LogCategory.LIFECYCLE, "TRIP_STOPPED", mapOf("epoch" to snapshot.connectionEpoch.toLong()))
        emit(ActiveTripUiEvent.ArrivalSummary)
    }

    /** Drops the link without touching the last maneuver; the amber banner stays up until reconnected. */
    private fun simulateLinkDrop() {
        val snapshot = sessionStateMachine.current()
        if (reconnectActive) return
        if (snapshot.state != WatchSessionState.NAVIGATING && snapshot.state != WatchSessionState.SESSION_PAUSED) {
            return
        }
        val now = clock.nowMs()
        val next = sessionStateMachine.dispatch(SessionEvent.Disconnected(now))
        if (next.state != WatchSessionState.DISCONNECTED) return
        reconnectActive = true
        reconnectAttempt = 0
        lastAttemptMonoMs = now
        logger.event(
            LogCategory.TRANSPORT,
            "TRIP_LINK_DROPPED",
            mapOf("epoch" to snapshot.connectionEpoch.toLong()),
        )
    }

    /** Two-stage ladder: retry before the delay elapses is dropped, the final stage restores the link. */
    private fun retryReconnect() {
        if (!reconnectActive) return
        val now = clock.nowMs()
        val waited = now - lastAttemptMonoMs
        val delay = ReconnectBackoff.delayMs(reconnectAttempt)
        if (waited < delay) {
            logger.event(
                LogCategory.TRANSPORT,
                "TRIP_RECONNECT_EARLY",
                mapOf("waited_ms" to waited, "delay_ms" to delay),
            )
            return
        }
        lastAttemptMonoMs = now
        if (reconnectAttempt < ReconnectBackoff.finalAttempt) {
            reconnectAttempt += 1
            logger.event(
                LogCategory.TRANSPORT,
                "TRIP_RECONNECT_BACKOFF",
                mapOf("attempt" to reconnectAttempt.toLong(), "delay_ms" to ReconnectBackoff.delayMs(reconnectAttempt)),
            )
            refresh()
            return
        }
        completeReconnect(now)
    }

    /** Re-handshake on a fresh epoch, then replay the last step so navigation resumes where it left off. */
    private fun completeReconnect(now: Long) {
        val lastNav = sessionStore.state.value.activeDemo?.nav ?: sampleNav()
        var snapshot = sessionStateMachine.dispatch(SessionEvent.TransportConnected(now))
        snapshot = sessionStateMachine.dispatch(SessionEvent.HandshakeAck(snapshot.connectionEpoch, now))
        snapshot = sessionStateMachine.dispatch(SessionEvent.SessionStarted(snapshot.connectionEpoch, now))
        snapshot = sessionStateMachine.dispatch(
            SessionEvent.NavigationUpdated(snapshot.connectionEpoch, lastNav.copy(monoTimestampMs = now)),
        )
        clearReconnect()
        logger.event(
            LogCategory.TRANSPORT,
            "TRIP_RECONNECTED",
            mapOf("epoch" to snapshot.connectionEpoch.toLong()),
        )
    }

    /**
     * `WATCH_COMMAND` entry point. Frames carrying a stale [epoch] are dropped by the FSM guard;
     * an accepted `STOP_NAVIGATION` records [StoppedBy.WATCH], evicts RAM and shows the summary.
     */
    fun onWatchCommand(epoch: Int, command: WatchCommand) {
        when (command) {
            WatchCommand.STOP_NAVIGATION -> stopFromWatch(epoch)
        }
    }

    private fun stopFromWatch(epoch: Int) {
        val snapshot = sessionStateMachine.current()
        if (epoch != snapshot.connectionEpoch) {
            logger.event(LogCategory.TRANSPORT, "TRIP_WATCH_STOP_STALE", mapOf("epoch" to epoch.toLong()))
            return
        }
        val next = sessionStateMachine.dispatch(
            SessionEvent.StopRequested(epoch, StoppedBy.WATCH, clock.nowMs()),
        )
        if (next.state != WatchSessionState.SESSION_ENDED) return
        clearReconnect()
        sessionStore.finishDemo(StoppedBy.WATCH)
        logger.event(
            LogCategory.LIFECYCLE,
            "TRIP_STOPPED",
            mapOf("epoch" to epoch.toLong(), "by" to StoppedBy.WATCH.ordinal.toLong()),
        )
        emit(ActiveTripUiEvent.ArrivalSummary)
    }

    private fun clearReconnect() {
        reconnectActive = false
        reconnectAttempt = 0
    }

    private fun emit(event: ActiveTripUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
