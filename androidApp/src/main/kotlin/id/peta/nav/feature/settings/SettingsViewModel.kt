package id.peta.nav.feature.settings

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

class SettingsViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toSettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _events = Channel<SettingsUiEvent>(Channel.BUFFERED)
    val events: Flow<SettingsUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _uiState.value = _uiState.value.copy(locale = state.preferences.locale)
            }
        }
    }

    fun onAction(action: SettingsUiAction) {
        when (action) {
            is SettingsUiAction.OpenRow -> openRow(action.id)
        }
    }

    private fun openRow(id: SettingsRowId) {
        logger.event(LogCategory.LIFECYCLE, "SETTINGS_ROW_OPENED", mapOf("row" to id.ordinal.toLong()))
        emit(eventFor(id))
    }

    private fun eventFor(id: SettingsRowId): SettingsUiEvent = when (id) {
        SettingsRowId.PRO -> SettingsUiEvent.OpenPaywall
        SettingsRowId.GUIDANCE -> SettingsUiEvent.OpenGuidance
        SettingsRowId.WATCH_DISPLAY -> SettingsUiEvent.OpenWatchDisplay
        SettingsRowId.REPOSTER -> SettingsUiEvent.OpenReposter
        SettingsRowId.STABILITY -> SettingsUiEvent.OpenStability
        SettingsRowId.LANGUAGE -> SettingsUiEvent.OpenLanguage
        SettingsRowId.PRIVACY -> SettingsUiEvent.OpenPrivacy
        SettingsRowId.UPDATE -> SettingsUiEvent.OpenUpdates
        SettingsRowId.ABOUT -> SettingsUiEvent.OpenAbout
    }

    private fun emit(event: SettingsUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
