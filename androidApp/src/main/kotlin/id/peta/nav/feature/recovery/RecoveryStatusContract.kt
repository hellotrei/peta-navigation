package id.peta.nav.feature.recovery

import androidx.compose.runtime.Immutable
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.i18n.AppLocale

@Immutable
data class RecoveryStatusUiState(
    val locale: AppLocale = AppLocale.ID,
    val notificationMissing: Boolean = false,
    val linkDropped: Boolean = false,
    val pairedWatchName: String? = null,
    val rulesetRolledBack: Boolean = false,
    val noWatchPaired: Boolean = false,
) {
    val allHealthy: Boolean
        get() = !notificationMissing && !linkDropped && !rulesetRolledBack && !noWatchPaired

    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): RecoveryStatusUiState =
            RecoveryStatusUiState(
                locale = locale,
                notificationMissing = true,
                linkDropped = true,
                pairedWatchName = "Galaxy Watch 7",
                rulesetRolledBack = true,
                noWatchPaired = true,
            )
    }
}

internal fun UiSessionState.toRecoveryStatusUiState(): RecoveryStatusUiState =
    RecoveryStatusUiState(
        locale = preferences.locale,
        notificationMissing = !readiness.notificationAccess,
        linkDropped = pairedWatch != null && !readiness.watchLinked,
        pairedWatchName = pairedWatch?.displayName,
        rulesetRolledBack = preferences.rulesetRolledBack,
        noWatchPaired = pairedWatch == null,
    )

sealed interface RecoveryStatusUiAction {
    data object EnableNotifications : RecoveryStatusUiAction
    data object ReconnectWatch : RecoveryStatusUiAction
    data object ConnectWatch : RecoveryStatusUiAction
    data object OpenDemo : RecoveryStatusUiAction
    data object Dismiss : RecoveryStatusUiAction
}

sealed interface RecoveryStatusUiEvent {
    data object OpenDisclosure : RecoveryStatusUiEvent
    data object OpenNearbyWatches : RecoveryStatusUiEvent
    data object OpenDemoMode : RecoveryStatusUiEvent
    data object Dismiss : RecoveryStatusUiEvent
}
