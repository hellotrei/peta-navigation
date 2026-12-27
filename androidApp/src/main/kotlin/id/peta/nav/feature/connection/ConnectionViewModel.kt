package id.peta.nav.feature.connection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

class ConnectionViewModel(
    private val dispatchers: DispatcherProvider,
    private val clock: MonotonicClock,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toConnectionUiState())
    val uiState: StateFlow<ConnectionUiState> = _uiState.asStateFlow()

    private val _events = Channel<ConnectionUiEvent>(Channel.BUFFERED)
    val events: Flow<ConnectionUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state -> _uiState.value = state.toConnectionUiState() }
        }
    }

    fun onAction(action: ConnectionUiAction) {
        when (action) {
            is ConnectionUiAction.SetReposterEnabled -> setReposterEnabled(action.enabled)
            ConnectionUiAction.OpenWatchPicker -> {
                logger.event(LogCategory.LIFECYCLE, "WATCH_PICKER_OPENED")
                emit(ConnectionUiEvent.OpenNearbyWatches)
            }
            ConnectionUiAction.OpenOemWizard -> {
                logger.event(LogCategory.LIFECYCLE, "OEM_WIZARD_REQUESTED")
                emit(ConnectionUiEvent.OpenOemWizard)
            }
            ConnectionUiAction.OpenIllustratedGuide -> {
                logger.event(LogCategory.LIFECYCLE, "NAVLINK_GUIDE_OPENED")
                emit(ConnectionUiEvent.OpenIllustratedGuide)
            }
            ConnectionUiAction.OpenRecovery -> {
                logger.event(LogCategory.LIFECYCLE, "RECOVERY_OPENED")
                emit(ConnectionUiEvent.OpenRecovery)
            }
            ConnectionUiAction.RunPocketPing -> {
                logger.event(LogCategory.DIAGNOSTICS, "PING_REQUESTED", mapOf("mono_ms" to clock.nowMs()))
                emit(ConnectionUiEvent.OpenPocketTest)
            }
        }
    }

    private fun setReposterEnabled(enabled: Boolean) {
        sessionStore.updatePreferences { it.copy(reposterEnabled = enabled) }
        logger.event(
            LogCategory.LIFECYCLE,
            "REPOSTER_TOGGLED",
            mapOf("enabled" to if (enabled) 1L else 0L),
        )
    }

    private fun emit(event: ConnectionUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
