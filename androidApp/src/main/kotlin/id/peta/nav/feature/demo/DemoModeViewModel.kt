package id.peta.nav.feature.demo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.data.DemoRouteCatalog
import id.peta.nav.data.DemoRouteStep
import id.peta.nav.shared.engine.NavGateState
import id.peta.nav.shared.engine.SessionEvent
import id.peta.nav.shared.engine.StoppedBy
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.model.CanonicalNavState
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Self-contained demo simulator: no paired watch, no permissions, no session store writes.
 * Reuses [DemoRouteCatalog] + its own [WatchSessionStateMachine] so the real trip state stays untouched.
 */
class DemoModeViewModel(
    private val dispatchers: DispatcherProvider,
    private val clock: MonotonicClock,
    private val logger: SafeLogger,
    private val sessionStateMachine: WatchSessionStateMachine = WatchSessionStateMachine(),
    locale: AppLocale = AppLocale.ID,
) : ViewModel() {

    private val route = DemoRouteCatalog.routes.first()
    private var stepIndex = 0
    private var seq: UByte = 0u
    private var playing = false
    private var ticker: Job? = null

    private val _uiState = MutableStateFlow(DemoModeUiState.placeholder(locale))
    val uiState: StateFlow<DemoModeUiState> = _uiState.asStateFlow()

    private val _events = Channel<DemoModeUiEvent>(Channel.BUFFERED)
    val events: Flow<DemoModeUiEvent> = _events.receiveAsFlow()

    fun onAction(action: DemoModeUiAction) {
        when (action) {
            DemoModeUiAction.Play -> play()
            DemoModeUiAction.Pause -> pause()
            DemoModeUiAction.NextTurn -> nextTurn()
            DemoModeUiAction.Stop -> stop()
            DemoModeUiAction.ToggleAmbient -> toggleAmbient()
            DemoModeUiAction.Reset -> reset()
        }
    }

    private fun play() {
        if (_uiState.value.arrived) return
        val snapshot = sessionStateMachine.current()
        when (snapshot.state) {
            WatchSessionState.NAVIGATING -> Unit
            WatchSessionState.SESSION_PAUSED -> sessionStateMachine.dispatch(
                SessionEvent.SessionResumed(snapshot.connectionEpoch, clock.nowMs()),
            )
            else -> startSession()
        }
        playing = true
        logger.event(LogCategory.LIFECYCLE, "DEMO_PLAY", mapOf("step" to stepIndex.toLong()))
        push()
        startTicker()
    }

    private fun pause() {
        val snapshot = sessionStateMachine.current()
        if (snapshot.state != WatchSessionState.NAVIGATING) return
        sessionStateMachine.dispatch(SessionEvent.SessionPaused(snapshot.connectionEpoch, clock.nowMs()))
        playing = false
        stopTicker()
        logger.event(LogCategory.LIFECYCLE, "DEMO_PAUSE", mapOf("step" to stepIndex.toLong()))
        push()
    }

    private fun nextTurn() {
        if (_uiState.value.arrived) return
        if (sessionStateMachine.current().state !in ACTIVE_STATES) startSession()
        advance()
        if (playing) startTicker()
    }

    /** Advances one route step through the FSM; false once the destination gate is reached. */
    private fun advance(): Boolean {
        val next = stepIndex + 1
        if (next >= route.steps.size) return false
        stepIndex = next
        seq = (seq + 1u).toUByte()
        val pausedBefore = sessionStateMachine.current().state == WatchSessionState.SESSION_PAUSED
        val epoch = sessionStateMachine.current().connectionEpoch
        val updated = sessionStateMachine.dispatch(SessionEvent.NavigationUpdated(epoch, navFor(route.steps[stepIndex])))
        if (updated.navGate == NavGateState.AT_DESTINATION_GATE) {
            arrive(epoch)
            return false
        }
        if (pausedBefore && updated.state == WatchSessionState.NAVIGATING) {
            sessionStateMachine.dispatch(SessionEvent.SessionPaused(epoch, clock.nowMs()))
        }
        logger.event(LogCategory.LIFECYCLE, "DEMO_STEP", mapOf("step" to stepIndex.toLong()))
        push()
        return true
    }

    private fun arrive(epoch: Int) {
        sessionStateMachine.dispatch(SessionEvent.Arrived(epoch, clock.nowMs()))
        playing = false
        stopTicker()
        logger.event(LogCategory.LIFECYCLE, "DEMO_ARRIVED", mapOf("turns" to route.steps.size.toLong()))
        push()
    }

    private fun push() {
        val snapshot = sessionStateMachine.current()
        val arrived = snapshot.state == WatchSessionState.ARRIVED
        val step = route.steps[stepIndex]
        _uiState.update { state ->
            state.copy(
                hero = demoHero(step, arrived, state.locale),
                stepIndex = stepIndex,
                stepCount = route.steps.size,
                playing = playing && !arrived,
                paused = snapshot.state == WatchSessionState.SESSION_PAUSED,
                arrived = arrived,
                arrival = if (arrived) {
                    DemoArrivalUi(
                        turnCount = route.steps.size,
                        distanceText = demoDistanceText(route.steps.first().remainingDistMeters, state.locale),
                    )
                } else {
                    null
                },
            )
        }
    }

    private fun toggleAmbient() {
        _uiState.update { it.copy(ambient = !it.ambient) }
        logger.event(
            LogCategory.LIFECYCLE,
            "DEMO_AMBIENT",
            mapOf("ambient" to if (_uiState.value.ambient) 1L else 0L),
        )
    }

    /** Clean reset back to the first step without leaving the screen. */
    private fun reset() {
        clear()
        logger.event(LogCategory.LIFECYCLE, "DEMO_RESET")
        push()
    }

    /** Stops the simulated session, clears it and returns to the previous screen. */
    private fun stop() {
        clear()
        logger.event(LogCategory.LIFECYCLE, "DEMO_STOPPED")
        push()
        emit(DemoModeUiEvent.Dismiss)
    }

    private fun clear() {
        val snapshot = sessionStateMachine.current()
        if (snapshot.state in STOPPABLE_STATES) {
            sessionStateMachine.dispatch(
                SessionEvent.StopRequested(snapshot.connectionEpoch, StoppedBy.PHONE, clock.nowMs()),
            )
        }
        stopTicker()
        playing = false
        stepIndex = 0
        seq = 0u
    }

    private fun startSession() {
        val now = clock.nowMs()
        var snapshot = sessionStateMachine.current()
        snapshot = sessionStateMachine.dispatch(SessionEvent.TransportConnected(now))
        snapshot = sessionStateMachine.dispatch(SessionEvent.HandshakeAck(snapshot.connectionEpoch, now))
        snapshot = sessionStateMachine.dispatch(SessionEvent.SessionStarted(snapshot.connectionEpoch, now))
        sessionStateMachine.dispatch(SessionEvent.NavigationUpdated(snapshot.connectionEpoch, navFor(route.steps[stepIndex])))
    }

    private fun navFor(step: DemoRouteStep): CanonicalNavState = CanonicalNavState(
        sessionId = SESSION_ID,
        seq = seq,
        maneuver = step.maneuver,
        distToTurnMeters = step.distToTurnMeters,
        remainingDistMeters = step.remainingDistMeters,
        etaMinutes = step.etaMinutes,
        streetName = step.streetName,
        haptic = step.haptic,
        flags = step.flags,
        monoTimestampMs = clock.nowMs(),
    )

    private fun startTicker() {
        stopTicker()
        ticker = viewModelScope.launch(dispatchers.default) {
            while (isActive) {
                delay(STEP_INTERVAL_MS)
                if (!_uiState.value.playing || !advance()) break
            }
        }
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }

    private fun emit(event: DemoModeUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }

    override fun onCleared() {
        stopTicker()
        super.onCleared()
    }

    companion object {
        const val STEP_INTERVAL_MS = 2_000L
        private const val SESSION_ID: UShort = 1u
        private val ACTIVE_STATES = setOf(
            WatchSessionState.SESSION_STARTED,
            WatchSessionState.NAVIGATING,
            WatchSessionState.SESSION_PAUSED,
        )
        private val STOPPABLE_STATES = setOf(
            WatchSessionState.SESSION_STARTED,
            WatchSessionState.NAVIGATING,
            WatchSessionState.SESSION_PAUSED,
            WatchSessionState.ARRIVED,
        )
    }
}
