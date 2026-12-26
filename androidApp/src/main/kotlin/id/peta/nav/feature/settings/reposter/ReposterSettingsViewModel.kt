package id.peta.nav.feature.settings.reposter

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

class ReposterSettingsViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toReposterSettingsUiState())
    val uiState: StateFlow<ReposterSettingsUiState> = _uiState.asStateFlow()

    private val _events = Channel<ReposterSettingsUiEvent>(Channel.BUFFERED)
    val events: Flow<ReposterSettingsUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _uiState.value = state.toReposterSettingsUiState()
            }
        }
    }

    fun onAction(action: ReposterSettingsUiAction) {
        when (action) {
            is ReposterSettingsUiAction.SetReposterEnabled -> setReposterEnabled(action.enabled)
            is ReposterSettingsUiAction.SetAsciiMode -> setAsciiMode(action.enabled)
            ReposterSettingsUiAction.Dismiss -> emit(ReposterSettingsUiEvent.Dismiss)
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

    private fun setAsciiMode(enabled: Boolean) {
        sessionStore.updatePreferences { it.copy(asciiMode = enabled) }
        logger.event(
            LogCategory.LIFECYCLE,
            "REPOSTER_ASCII_TOGGLED",
            mapOf("enabled" to if (enabled) 1L else 0L),
        )
    }

    private fun emit(event: ReposterSettingsUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
