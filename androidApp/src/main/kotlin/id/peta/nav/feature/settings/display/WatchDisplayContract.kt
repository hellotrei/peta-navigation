package id.peta.nav.feature.settings.display

import androidx.compose.runtime.Immutable
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.model.ManeuverCode

@Immutable
data class WatchDisplayUiState(
    val locale: AppLocale = AppLocale.ID,
    val ambient: Boolean = false,
    val streetTwoLines: Boolean = true,
    val useMiles: Boolean = false,
) {
    val previewManeuver: ManeuverCode get() = ManeuverCode.TURN_LEFT
    val modeLabelKey: LangKeys
        get() = if (ambient) LangKeys.WATCH_DISPLAY_MODE_AMBIENT else LangKeys.WATCH_DISPLAY_MODE_ACTIVE
    val distanceTextKey: LangKeys
        get() = if (useMiles) LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_MI else LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_KM
    val streetMaxLines: Int get() = if (streetTwoLines) TWO_LINES else ONE_LINE

    companion object {
        const val ONE_LINE = 1
        const val TWO_LINES = 2

        fun placeholder(locale: AppLocale = AppLocale.ID): WatchDisplayUiState =
            WatchDisplayUiState(locale = locale)
    }
}

internal fun UiSessionState.toWatchDisplayUiState(): WatchDisplayUiState =
    WatchDisplayUiState(
        locale = preferences.locale,
        ambient = preferences.watchAmbient,
        streetTwoLines = preferences.streetTwoLines,
        useMiles = preferences.useMiles,
    )

sealed interface WatchDisplayUiAction {
    data class SetAmbient(val enabled: Boolean) : WatchDisplayUiAction
    data class SetStreetTwoLines(val enabled: Boolean) : WatchDisplayUiAction
    data class SetUseMiles(val enabled: Boolean) : WatchDisplayUiAction
    data object Dismiss : WatchDisplayUiAction
}

sealed interface WatchDisplayUiEvent {
    data object Dismiss : WatchDisplayUiEvent
}
