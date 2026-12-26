package id.peta.nav.feature.disclosure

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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DisclosureViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DisclosureUiState.placeholder(locale = sessionStore.state.value.preferences.locale),
    )
    val uiState: StateFlow<DisclosureUiState> = _uiState.asStateFlow()

    private val _events = Channel<DisclosureUiEvent>(Channel.BUFFERED)
    val events: Flow<DisclosureUiEvent> = _events.receiveAsFlow()

    fun onAction(action: DisclosureUiAction) {
        when (action) {
            DisclosureUiAction.Accept -> accept()
            DisclosureUiAction.Dismiss -> dismiss()
        }
    }

    private fun accept() {
        sessionStore.setNotificationAccess(true)
        _uiState.update { it.copy(acknowledged = true) }
        logger.event(LogCategory.LIFECYCLE, "DISCLOSURE_ACCEPTED")
        emit(DisclosureUiEvent.OpenConnection)
    }

    private fun dismiss() {
        logger.event(LogCategory.LIFECYCLE, "DISCLOSURE_DISMISSED")
        emit(DisclosureUiEvent.Dismiss)
    }

    private fun emit(event: DisclosureUiEvent) {
        viewModelScope.launch(dispatchers.main) {
            _events.send(event)
        }
    }
}
