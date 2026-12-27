package id.peta.nav.feature.recovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.data.UiSessionStore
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

class RecoveryStatusViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toRecoveryStatusUiState())
    val uiState: StateFlow<RecoveryStatusUiState> = _uiState.asStateFlow()

    private val _events = Channel<RecoveryStatusUiEvent>(Channel.BUFFERED)
    val events: Flow<RecoveryStatusUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _uiState.value = state.toRecoveryStatusUiState()
            }
        }
    }

    fun onAction(action: RecoveryStatusUiAction) {
        when (action) {
            RecoveryStatusUiAction.EnableNotifications -> {
                logger.event(LogCategory.LIFECYCLE, "RECOVERY_NOTIF_CTA")
                emit(RecoveryStatusUiEvent.OpenDisclosure)
            }
            RecoveryStatusUiAction.ReconnectWatch,
            RecoveryStatusUiAction.ConnectWatch,
            -> {
                logger.event(LogCategory.LIFECYCLE, "RECOVERY_WATCH_CTA")
                emit(RecoveryStatusUiEvent.OpenNearbyWatches)
            }
            RecoveryStatusUiAction.OpenDemo -> {
                logger.event(LogCategory.LIFECYCLE, "RECOVERY_DEMO_CTA")
                emit(RecoveryStatusUiEvent.OpenDemoMode)
            }
            RecoveryStatusUiAction.Dismiss -> emit(RecoveryStatusUiEvent.Dismiss)
        }
    }

    private fun emit(event: RecoveryStatusUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
