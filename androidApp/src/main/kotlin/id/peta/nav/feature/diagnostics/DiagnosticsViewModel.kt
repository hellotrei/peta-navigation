package id.peta.nav.feature.diagnostics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.core.platform.SystemPermissionProbe
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.DisclosureRoute
import id.peta.nav.navigation.NearbyWatchesRoute
import id.peta.nav.navigation.OemWizardRoute
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class DiagnosticsViewModel(
    private val dispatchers: DispatcherProvider,
    private val clock: MonotonicClock,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val permissionProbe: SystemPermissionProbe,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toDiagnosticsUiState())
    val uiState: StateFlow<DiagnosticsUiState> = _uiState.asStateFlow()

    private val _events = Channel<DiagnosticsUiEvent>(Channel.BUFFERED)
    val events: Flow<DiagnosticsUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state -> _uiState.value = state.toDiagnosticsUiState() }
        }
    }

    fun onAction(action: DiagnosticsUiAction) {
        when (action) {
            is DiagnosticsUiAction.FixRow -> fixRow(action.id)
        }
    }

    private fun fixRow(id: DiagnosticsId) {
        logger.event(
            LogCategory.DIAGNOSTICS,
            "DIAG_FIX_REQUESTED",
            mapOf("row" to id.ordinal.toLong(), "mono_ms" to clock.nowMs()),
        )
        if (rowHealthy(id)) return
        when (id) {
            DiagnosticsId.WATCH_LINK -> navigator.navigate(NearbyWatchesRoute)
            DiagnosticsId.NOTIF_ACCESS -> navigator.navigate(DisclosureRoute)
            DiagnosticsId.BATTERY_OEM -> navigator.navigate(OemWizardRoute)
            DiagnosticsId.MAPS_CHANNEL -> _events.trySend(DiagnosticsUiEvent.OpenMapsNotificationSettings)
            DiagnosticsId.APP_NOT_PAUSED -> _events.trySend(DiagnosticsUiEvent.OpenAppDetails)
            DiagnosticsId.LIVE_UPDATES -> {
                val missing = permissionProbe.missingNotificationPermissions()
                if (missing.isNotEmpty()) {
                    _events.trySend(DiagnosticsUiEvent.RequestNotificationPermissions(missing))
                } else {
                    _events.trySend(DiagnosticsUiEvent.OpenPromotedNotificationSettings)
                }
            }
        }
    }

    private fun rowHealthy(id: DiagnosticsId): Boolean =
        _uiState.value.rows.firstOrNull { it.id == id }?.isHealthy ?: false
}
