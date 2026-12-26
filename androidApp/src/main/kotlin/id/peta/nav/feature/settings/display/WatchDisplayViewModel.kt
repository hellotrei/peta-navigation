package id.peta.nav.feature.settings.display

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

class WatchDisplayViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toWatchDisplayUiState())
    val uiState: StateFlow<WatchDisplayUiState> = _uiState.asStateFlow()

    private val _events = Channel<WatchDisplayUiEvent>(Channel.BUFFERED)
    val events: Flow<WatchDisplayUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _uiState.value = state.toWatchDisplayUiState()
            }
        }
    }

    fun onAction(action: WatchDisplayUiAction) {
        when (action) {
            is WatchDisplayUiAction.SetAmbient -> setAmbient(action.enabled)
            is WatchDisplayUiAction.SetStreetTwoLines -> setStreetTwoLines(action.enabled)
            is WatchDisplayUiAction.SetUseMiles -> setUseMiles(action.enabled)
            WatchDisplayUiAction.Dismiss -> emit(WatchDisplayUiEvent.Dismiss)
        }
    }

    private fun setAmbient(enabled: Boolean) {
        sessionStore.updatePreferences { it.copy(watchAmbient = enabled) }
        logToggle("WATCH_DISPLAY_AMBIENT_TOGGLED", enabled)
    }

    private fun setStreetTwoLines(enabled: Boolean) {
        sessionStore.updatePreferences { it.copy(streetTwoLines = enabled) }
        logToggle("WATCH_DISPLAY_STREET_LINES_TOGGLED", enabled)
    }

    private fun setUseMiles(enabled: Boolean) {
        sessionStore.updatePreferences { it.copy(useMiles = enabled) }
        logToggle("WATCH_DISPLAY_UNITS_TOGGLED", enabled)
    }

    private fun logToggle(code: String, enabled: Boolean) {
        logger.event(LogCategory.LIFECYCLE, code, mapOf("enabled" to if (enabled) 1L else 0L))
    }

    private fun emit(event: WatchDisplayUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
