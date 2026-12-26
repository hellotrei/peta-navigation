package id.peta.nav.feature.home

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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    // ponytail: RAM-only toggle, move into SessionPreferences when prefs persistence lands
    private val autoStart = MutableStateFlow(true)

    private val _uiState = MutableStateFlow(sessionStore.state.value.toHomeUiState(autoStart.value))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _events = Channel<HomeUiEvent>(Channel.BUFFERED)
    val events: Flow<HomeUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            combine(sessionStore.state, autoStart) { state, enabled ->
                state.toHomeUiState(enabled)
            }.collect { state -> _uiState.value = state }
        }
    }

    fun onAction(action: HomeUiAction) {
        when (action) {
            is HomeUiAction.SetAutoStart -> setAutoStart(action.enabled)
            HomeUiAction.StartTrip -> navigate(LogCategory.LIFECYCLE, "HOME_TRIP_START", HomeUiEvent.OpenTripStart)
            HomeUiAction.OpenDevice -> navigate(LogCategory.LIFECYCLE, "HOME_DEVICE_OPENED", HomeUiEvent.OpenConnection)
            HomeUiAction.OpenDiagnostics -> navigate(
                LogCategory.DIAGNOSTICS,
                "HOME_DIAGNOSTICS_OPENED",
                HomeUiEvent.OpenDiagnostics,
            )
            HomeUiAction.OpenMirroring -> navigate(LogCategory.LIFECYCLE, "HOME_MIRRORING_OPENED", HomeUiEvent.OpenMirroring)
        }
    }

    private fun setAutoStart(enabled: Boolean) {
        autoStart.value = enabled
        logger.event(
            LogCategory.LIFECYCLE,
            "AUTO_START_TOGGLED",
            mapOf("enabled" to if (enabled) 1L else 0L),
        )
    }

    private fun navigate(category: LogCategory, code: String, event: HomeUiEvent) {
        logger.event(category, code)
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
