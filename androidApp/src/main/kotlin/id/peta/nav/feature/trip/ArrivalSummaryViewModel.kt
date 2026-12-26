package id.peta.nav.feature.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.engine.StoppedBy
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Arrival gate: aggregates anonymous metrics, then forces Zero-PII RAM eviction
 * of the route steps before rendering the summary.
 */
class ArrivalSummaryViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val sessionStateMachine: WatchSessionStateMachine,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ArrivalSummaryUiState.placeholder(sessionStore.state.value.preferences.locale),
    )
    val uiState: StateFlow<ArrivalSummaryUiState> = _uiState.asStateFlow()

    private val _events = Channel<ArrivalSummaryUiEvent>(Channel.BUFFERED)
    val events: Flow<ArrivalSummaryUiEvent> = _events.receiveAsFlow()

    init {
        val stoppedBy = resolveStoppedBy()
        val summary = sessionStore.finishDemo(stoppedBy)
        val evicted = sessionStore.state.value.activeDemo == null
        _uiState.value = arrivalSummaryUi(
            summary = summary,
            ramEvicted = evicted,
            locale = sessionStore.state.value.preferences.locale,
        )
        logger.event(
            LogCategory.LIFECYCLE,
            "TRIP_ARRIVAL_SUMMARY",
            mapOf(
                "stopped_by" to stoppedBy.ordinal.toLong(),
                "evicted" to if (evicted) 1L else 0L,
            ),
        )
    }

    fun onAction(action: ArrivalSummaryUiAction) {
        when (action) {
            ArrivalSummaryUiAction.BackToHome -> returnHome()
        }
    }

    /** Arrival state owns the badge; a bidirectional stop falls back to its recorded trigger. */
    private fun resolveStoppedBy(): StoppedBy {
        val snapshot = sessionStateMachine.current()
        if (snapshot.state == WatchSessionState.ARRIVED) return StoppedBy.ARRIVED
        return snapshot.stoppedBy ?: StoppedBy.PHONE
    }

    private fun returnHome() {
        logger.event(LogCategory.LIFECYCLE, "TRIP_ARRIVAL_HOME")
        viewModelScope.launch(dispatchers.main) { _events.send(ArrivalSummaryUiEvent.ReturnHome) }
    }
}
