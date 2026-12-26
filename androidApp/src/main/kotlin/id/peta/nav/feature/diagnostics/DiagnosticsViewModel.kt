package id.peta.nav.feature.diagnostics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.data.SessionReadiness
import id.peta.nav.data.UiSessionStore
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

class DiagnosticsViewModel(
    private val dispatchers: DispatcherProvider,
    private val clock: MonotonicClock,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toDiagnosticsUiState())
    val uiState: StateFlow<DiagnosticsUiState> = _uiState.asStateFlow()

    private val _events = Channel<DiagnosticsUiEvent>(Channel.BUFFERED)
    val events: Flow<DiagnosticsUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state -> _uiState.value = state.toDiagnosticsUiState() }
        }
    }

    fun onAction(action: DiagnosticsUiAction) {
        when (action) {
            is DiagnosticsUiAction.FixRow -> fixRow(action.id)
        }
    }

    private fun fixRow(id: DiagnosticsId) {
        logger.event(
            LogCategory.DIAGNOSTICS,
            "DIAG_FIX_REQUESTED",
            mapOf("row" to id.ordinal.toLong(), "mono_ms" to clock.nowMs()),
        )
        when (id) {
            DiagnosticsId.WATCH_LINK -> if (!rowHealthy(id)) emit(DiagnosticsUiEvent.OpenNearbyWatches)
            DiagnosticsId.NOTIF_ACCESS -> if (!rowHealthy(id)) emit(DiagnosticsUiEvent.OpenDisclosure)
            DiagnosticsId.BATTERY_OEM -> if (!rowHealthy(id)) emit(DiagnosticsUiEvent.OpenOemWizard)
            // ponytail: simulated toggles until real system probes land, swap for live checks then
            DiagnosticsId.MAPS_CHANNEL -> toggle { it.copy(mapsChannelReady = !it.mapsChannelReady) }
            DiagnosticsId.APP_NOT_PAUSED -> toggle { it.copy(appNotPaused = !it.appNotPaused) }
            DiagnosticsId.LIVE_UPDATES -> toggle { it.copy(liveUpdatesReady = !it.liveUpdatesReady) }
        }
    }

    private fun rowHealthy(id: DiagnosticsId): Boolean =
        _uiState.value.rows.firstOrNull { it.id == id }?.isHealthy ?: false

    private fun toggle(transform: (SessionReadiness) -> SessionReadiness) {
        sessionStore.updateReadiness(transform)
    }

    private fun emit(event: DiagnosticsUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
