package id.peta.nav.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ConnectionRoute
import id.peta.nav.navigation.DiagnosticsRoute
import id.peta.nav.navigation.PetaRoutes
import id.peta.nav.navigation.TripStartRoute
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class HomeViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val navigator: Navigator,
) : ViewModel() {

    // ponytail: RAM-only toggle, move into SessionPreferences when prefs persistence lands
    private val autoStart = MutableStateFlow(true)

    private val _uiState = MutableStateFlow(sessionStore.state.value.toHomeUiState(autoStart.value))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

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
            HomeUiAction.StartTrip -> navigate(LogCategory.LIFECYCLE, "HOME_TRIP_START", TripStartRoute)
            HomeUiAction.OpenDevice -> navigate(LogCategory.LIFECYCLE, "HOME_DEVICE_OPENED", ConnectionRoute)
            HomeUiAction.OpenDiagnostics -> navigate(
                LogCategory.DIAGNOSTICS,
                "HOME_DIAGNOSTICS_OPENED",
                DiagnosticsRoute,
            )
            HomeUiAction.OpenMirroring -> navigate(
                LogCategory.LIFECYCLE,
                "HOME_MIRRORING_OPENED",
                PetaRoutes.mirroringDestination(
                    notificationAccess = _uiState.value.notificationAccess,
                    hasActiveTrip = sessionStore.state.value.activeDemo != null,
                ),
            )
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

    private fun navigate(category: LogCategory, code: String, key: NavKey) {
        logger.event(category, code)
        navigator.navigate(key)
    }
}
