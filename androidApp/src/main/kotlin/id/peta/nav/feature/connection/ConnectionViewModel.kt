package id.peta.nav.feature.connection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.IllustratedGuideRoute
import id.peta.nav.navigation.NearbyWatchesRoute
import id.peta.nav.navigation.OemWizardRoute
import id.peta.nav.navigation.PocketTestRoute
import id.peta.nav.navigation.RecoveryStatusRoute
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ConnectionViewModel(
    private val dispatchers: DispatcherProvider,
    private val clock: MonotonicClock,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toConnectionUiState())
    val uiState: StateFlow<ConnectionUiState> = _uiState.asStateFlow()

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
                navigator.navigate(NearbyWatchesRoute)
            }
            ConnectionUiAction.OpenOemWizard -> {
                logger.event(LogCategory.LIFECYCLE, "OEM_WIZARD_REQUESTED")
                navigator.navigate(OemWizardRoute)
            }
            ConnectionUiAction.OpenIllustratedGuide -> {
                logger.event(LogCategory.LIFECYCLE, "NAVLINK_GUIDE_OPENED")
                navigator.navigate(IllustratedGuideRoute)
            }
            ConnectionUiAction.OpenRecovery -> {
                logger.event(LogCategory.LIFECYCLE, "RECOVERY_OPENED")
                navigator.navigate(RecoveryStatusRoute)
            }
            ConnectionUiAction.RunPocketPing -> {
                logger.event(LogCategory.DIAGNOSTICS, "PING_REQUESTED", mapOf("mono_ms" to clock.nowMs()))
                navigator.navigate(PocketTestRoute)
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
}
