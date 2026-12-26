package id.peta.nav.feature.home

import androidx.compose.runtime.Immutable
import id.peta.nav.core.ui.component.WatchHudPreviewUi
import id.peta.nav.data.SessionReadiness
import id.peta.nav.data.UiSessionState
import id.peta.nav.feature.diagnostics.toDiagnosticsRows
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.ManeuverCode

@Immutable
data class HomeUiState(
    val locale: AppLocale = AppLocale.ID,
    val hero: WatchHudPreviewUi = homeHero(AppLocale.ID),
    val autoStartMirroring: Boolean = true,
    val watchName: String? = null,
    val diagReadyCount: Int = 0,
    val diagTotalCount: Int = 0,
    val notificationAccess: Boolean = false,
) {
    val allReady: Boolean get() = diagTotalCount > 0 && diagReadyCount == diagTotalCount

    /** Unresolved readiness rows shown on the header bell badge. */
    val pendingCount: Int get() = (diagTotalCount - diagReadyCount).coerceAtLeast(0)

    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): HomeUiState = HomeUiState(
            locale = locale,
            hero = homeHero(locale),
            diagTotalCount = SessionReadiness().toDiagnosticsRows().size,
        )
    }
}

/** Static HUD sample for the watch preview hero; no navigation session runs on Home. */
internal fun homeHero(locale: AppLocale): WatchHudPreviewUi = WatchHudPreviewUi(
    maneuver = ManeuverCode.TURN_LEFT,
    distanceText = LangProvider.get(LangKeys.HOME_HERO_DISTANCE, locale),
    streetName = LangProvider.get(LangKeys.HOME_HERO_STREET, locale),
    etaText = LangProvider.get(LangKeys.HOME_HERO_ETA, locale),
)

internal fun UiSessionState.toHomeUiState(autoStartMirroring: Boolean): HomeUiState {
    val rows = readiness.toDiagnosticsRows()
    return HomeUiState(
        locale = preferences.locale,
        hero = homeHero(preferences.locale),
        autoStartMirroring = autoStartMirroring,
        watchName = pairedWatch?.displayName,
        diagReadyCount = rows.count { it.isHealthy },
        diagTotalCount = rows.size,
        notificationAccess = readiness.notificationAccess,
    )
}

sealed interface HomeUiAction {
    data class SetAutoStart(val enabled: Boolean) : HomeUiAction
    data object StartTrip : HomeUiAction
    data object OpenDevice : HomeUiAction
    data object OpenDiagnostics : HomeUiAction
    data object OpenMirroring : HomeUiAction
}

sealed interface HomeUiEvent {
    data object OpenTripStart : HomeUiEvent
    data object OpenConnection : HomeUiEvent
    data object OpenDiagnostics : HomeUiEvent
    data object OpenMirroring : HomeUiEvent
}
