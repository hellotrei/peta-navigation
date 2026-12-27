package id.peta.nav.feature.recovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.feature.demo.api.DemoModeRoute
import id.peta.nav.navigation.DisclosureRoute
import id.peta.nav.navigation.NearbyWatchesRoute
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RecoveryStatusViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toRecoveryStatusUiState())
    val uiState: StateFlow<RecoveryStatusUiState> = _uiState.asStateFlow()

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
                navigator.navigate(DisclosureRoute)
            }
            RecoveryStatusUiAction.ReconnectWatch,
            RecoveryStatusUiAction.ConnectWatch,
            -> {
                logger.event(LogCategory.LIFECYCLE, "RECOVERY_WATCH_CTA")
                navigator.navigate(NearbyWatchesRoute)
            }
            RecoveryStatusUiAction.OpenDemo -> {
                logger.event(LogCategory.LIFECYCLE, "RECOVERY_DEMO_CTA")
                navigator.navigate(DemoModeRoute(_uiState.value.locale.name))
            }
            RecoveryStatusUiAction.Dismiss -> navigator.goBack()
        }
    }
}
