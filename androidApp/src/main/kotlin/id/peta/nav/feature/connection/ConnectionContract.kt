package id.peta.nav.feature.connection

import androidx.compose.runtime.Immutable
import id.peta.nav.data.SessionReadiness
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.i18n.AppLocale

@Immutable
data class ConnectionUiState(
    val locale: AppLocale = AppLocale.ID,
    val phoneReady: Boolean = false,
    val watchReady: Boolean = false,
    val watchName: String? = null,
    val linkDropped: Boolean = false,
    val reposterEnabled: Boolean = false,
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): ConnectionUiState =
            ConnectionUiState(locale = locale)
    }
}

/** Phone readiness needs both notification access and OEM battery exemption. */
internal fun SessionReadiness.phoneReady(): Boolean = notificationAccess && batteryUnrestricted

/** A watch link is only healthy when a device is paired and still reported linked. */
internal fun UiSessionState.watchLinkHealthy(): Boolean = pairedWatch != null && readiness.watchLinked

internal fun UiSessionState.toConnectionUiState(): ConnectionUiState = ConnectionUiState(
    locale = preferences.locale,
    phoneReady = readiness.phoneReady(),
    watchReady = watchLinkHealthy(),
    watchName = pairedWatch?.displayName,
    linkDropped = pairedWatch != null && !readiness.watchLinked,
    reposterEnabled = preferences.reposterEnabled,
)

sealed interface ConnectionUiAction {
    data object OpenWatchPicker : ConnectionUiAction
    data object OpenOemWizard : ConnectionUiAction
    data object OpenIllustratedGuide : ConnectionUiAction
    data object OpenRecovery : ConnectionUiAction
    data object RunPocketPing : ConnectionUiAction
    data class SetReposterEnabled(val enabled: Boolean) : ConnectionUiAction
}

sealed interface ConnectionUiEvent {
    data object OpenNearbyWatches : ConnectionUiEvent
    data object OpenOemWizard : ConnectionUiEvent
    data object OpenPocketTest : ConnectionUiEvent
    data object OpenDisclosure : ConnectionUiEvent
    data object OpenIllustratedGuide : ConnectionUiEvent
    data object OpenRecovery : ConnectionUiEvent
}
