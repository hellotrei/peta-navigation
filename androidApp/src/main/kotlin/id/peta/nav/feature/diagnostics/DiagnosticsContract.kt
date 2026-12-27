package id.peta.nav.feature.diagnostics

import androidx.compose.runtime.Immutable
import id.peta.nav.data.SessionReadiness
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys

enum class DiagnosticsId {
    WATCH_LINK,
    NOTIF_ACCESS,
    BATTERY_OEM,
    MAPS_CHANNEL,
    APP_NOT_PAUSED,
    LIVE_UPDATES,
}

@Immutable
data class DiagnosticsRowUi(
    val id: DiagnosticsId,
    val labelKey: LangKeys,
    val isHealthy: Boolean,
)

@Immutable
data class DiagnosticsUiState(
    val locale: AppLocale = AppLocale.ID,
    val rows: List<DiagnosticsRowUi> = emptyList(),
    val readyCount: Int = 0,
) {
    val totalCount: Int get() = rows.size

    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): DiagnosticsUiState = DiagnosticsUiState(
            locale = locale,
            rows = SessionReadiness().toDiagnosticsRows(),
            readyCount = 0,
        )
    }
}

internal fun SessionReadiness.toDiagnosticsRows(): List<DiagnosticsRowUi> = listOf(
    DiagnosticsRowUi(DiagnosticsId.WATCH_LINK, LangKeys.DIAG_ROW_WATCH_LINK, watchLinked),
    DiagnosticsRowUi(DiagnosticsId.NOTIF_ACCESS, LangKeys.DIAG_ROW_NOTIF_ACCESS, notificationAccess),
    DiagnosticsRowUi(DiagnosticsId.BATTERY_OEM, LangKeys.DIAG_ROW_BATTERY_OEM, batteryUnrestricted),
    DiagnosticsRowUi(DiagnosticsId.MAPS_CHANNEL, LangKeys.DIAG_ROW_MAPS_CHANNEL, mapsChannelReady),
    DiagnosticsRowUi(DiagnosticsId.APP_NOT_PAUSED, LangKeys.DIAG_ROW_APP_NOT_PAUSED, appNotPaused),
    DiagnosticsRowUi(DiagnosticsId.LIVE_UPDATES, LangKeys.DIAG_ROW_LIVE_UPDATES, liveUpdatesReady),
)

internal fun UiSessionState.toDiagnosticsUiState(): DiagnosticsUiState {
    val rows = readiness.toDiagnosticsRows()
    return DiagnosticsUiState(
        locale = preferences.locale,
        rows = rows,
        readyCount = rows.count { it.isHealthy },
    )
}

sealed interface DiagnosticsUiAction {
    data class FixRow(val id: DiagnosticsId) : DiagnosticsUiAction
}

sealed interface DiagnosticsUiEvent {
    data object OpenMapsNotificationSettings : DiagnosticsUiEvent
    data object OpenAppDetails : DiagnosticsUiEvent
    data class RequestNotificationPermissions(val permissions: List<String>) : DiagnosticsUiEvent
    data object OpenPromotedNotificationSettings : DiagnosticsUiEvent
}
