package id.peta.nav.feature.welcome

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

class WelcomeViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        WelcomeUiState.placeholder(sessionStore.state.value.preferences.locale),
    )
    val uiState: StateFlow<WelcomeUiState> = _uiState.asStateFlow()

    private val _events = Channel<WelcomeUiEvent>(Channel.BUFFERED)
    val events: Flow<WelcomeUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { store ->
                _uiState.update { it.copy(locale = store.preferences.locale) }
            }
        }
    }

    fun onAction(action: WelcomeUiAction) {
        when (action) {
            WelcomeUiAction.ConnectWatch -> dispatch("WELCOME_CONNECT", WelcomeUiEvent.OpenNearbyWatches)
            WelcomeUiAction.PickOtherBrand -> dispatch("WELCOME_BRAND", WelcomeUiEvent.OpenWatchBrand)
            WelcomeUiAction.OpenReposter -> dispatch("WELCOME_REPOSTER", WelcomeUiEvent.OpenReposterSettings)
            WelcomeUiAction.OpenDemo -> dispatch("WELCOME_DEMO", WelcomeUiEvent.OpenDemoMode)
        }
    }

    private fun dispatch(code: String, event: WelcomeUiEvent) {
        logger.event(LogCategory.LIFECYCLE, code)
        viewModelScope.launch(dispatchers.main) {
            _events.send(event)
        }
    }
}
