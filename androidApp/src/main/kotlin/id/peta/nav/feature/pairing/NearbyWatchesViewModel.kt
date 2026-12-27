package id.peta.nav.feature.pairing

import androidx.lifecycle.ViewModel
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.core.platform.SystemPermissionProbe
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ConnectionRoute
import id.peta.nav.navigation.DisclosureRoute
import id.peta.nav.shared.engine.SessionEvent
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.WatchBrand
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
import kotlinx.coroutines.flow.update

class NearbyWatchesViewModel(
    @Suppress("unused") private val dispatchers: DispatcherProvider,
    private val clock: MonotonicClock,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val sessionStateMachine: WatchSessionStateMachine,
    private val permissionProbe: SystemPermissionProbe,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        NearbyWatchesUiState.placeholder(locale = sessionStore.state.value.preferences.locale),
    )
    val uiState: StateFlow<NearbyWatchesUiState> = _uiState.asStateFlow()

    private val _events = Channel<NearbyWatchesUiEvent>(Channel.BUFFERED)
    val events: Flow<NearbyWatchesUiEvent> = _events.receiveAsFlow()

    init {
        requestBluetoothIfNeeded()
    }

    fun onAction(action: NearbyWatchesUiAction) {
        when (action) {
            is NearbyWatchesUiAction.SelectWatch -> selectWatch(action.watchId)
            is NearbyWatchesUiAction.PermissionResult -> handlePermissionResult(action.allGranted)
            NearbyWatchesUiAction.Rescan -> rescan()
            NearbyWatchesUiAction.Skip -> {
                logger.event(LogCategory.LIFECYCLE, "PAIRING_SKIPPED")
                navigateOnward()
            }
            NearbyWatchesUiAction.Close -> {
                logger.event(LogCategory.LIFECYCLE, "PAIRING_DISMISSED")
                navigator.goBack()
            }
        }
    }

    private fun requestBluetoothIfNeeded(): Boolean {
        val missing = permissionProbe.missingBluetoothPermissions()
        if (missing.isEmpty()) {
            sessionStore.setBluetoothPermissionsGranted(true)
            return false
        }
        sessionStore.setBluetoothPermissionsGranted(false)
        _uiState.update { it.copy(scanning = false, bluetoothPermissionRequired = true) }
        _events.trySend(NearbyWatchesUiEvent.RequestBluetoothPermissions(missing))
        logger.event(
            LogCategory.TRANSPORT,
            "PAIRING_BT_PERM_REQUESTED",
            mapOf("count" to missing.size.toLong()),
        )
        return true
    }

    private fun handlePermissionResult(allGranted: Boolean) {
        sessionStore.setBluetoothPermissionsGranted(allGranted)
        _uiState.update {
            it.copy(
                scanning = allGranted,
                bluetoothPermissionRequired = !allGranted,
            )
        }
        logger.event(
            LogCategory.TRANSPORT,
            if (allGranted) "PAIRING_BT_PERM_GRANTED" else "PAIRING_BT_PERM_DENIED",
        )
    }

    private fun selectWatch(watchId: String) {
        val state = _uiState.value
        val watch = state.watches.firstOrNull { it.id == watchId } ?: return
        if (
            watch.brand != WatchBrand.UNIVERSAL_REPOSTER &&
            !sessionStore.state.value.readiness.bluetoothPermissionsGranted &&
            requestBluetoothIfNeeded()
        ) {
            return
        }
        val now = clock.nowMs()

        sessionStore.pairWatch(
            id = "${watch.id}:${watch.maskedAddress}",
            brand = watch.brand,
            displayName = LangProvider.get(watch.nameKey, state.locale),
            negotiatedMtu = watch.negotiatedMtu,
        )
        val connected = sessionStateMachine.dispatch(SessionEvent.TransportConnected(now))
        sessionStateMachine.dispatch(SessionEvent.HandshakeAck(connected.connectionEpoch, now))

        _uiState.update { it.copy(selectedId = watch.id, scanning = false) }
        logger.event(
            LogCategory.TRANSPORT,
            "PAIRING_SELECTED",
            mapOf("brand" to watch.brand.ordinal.toLong(), "mtu" to watch.negotiatedMtu.toLong()),
        )
        navigateOnward()
    }

    private fun rescan() {
        if (requestBluetoothIfNeeded()) return
        _uiState.update {
            it.copy(
                watches = NearbyWatchesUiState.placeholder(it.locale).watches,
                selectedId = null,
                scanning = true,
                bluetoothPermissionRequired = false,
            )
        }
        logger.event(LogCategory.TRANSPORT, "PAIRING_RESCAN")
    }

    private fun navigateOnward() {
        val granted = sessionStore.state.value.readiness.notificationAccess
        navigator.navigate(if (granted) ConnectionRoute else DisclosureRoute)
    }
}
