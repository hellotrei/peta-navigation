package id.peta.nav.feature.settings.display

import androidx.compose.runtime.Immutable
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.WatchDisplayMode
import id.peta.nav.shared.model.WatchHudStyle
import id.peta.nav.shared.model.WatchModelCatalog
import id.peta.nav.shared.model.WatchModelOption
import id.peta.nav.shared.model.WatchShape
import id.peta.nav.shared.model.WatchSourceMode

/** Interactive tiles shown under the live Watch Display preview card. */
enum class WatchDisplayTile {
    MAP_MODE,
    TEXT_COLOR,
    INFO,
    VIBRATION,
    AOD,
    UNITS,
}

@Immutable
data class WatchDisplayUiState(
    val locale: AppLocale = AppLocale.ID,
    val ambient: Boolean = false,
    val streetTwoLines: Boolean = true,
    val useMiles: Boolean = false,
    val sourceMode: WatchSourceMode = WatchSourceMode.MIRRORING_MAPS,
    val displayMode: WatchDisplayMode = WatchDisplayMode.COMPACT,
    val hudStyle: WatchHudStyle = WatchHudStyle.LANE,
    val showCenterEta: Boolean = true,
    val showRingProgress: Boolean = true,
    val showStreetBottom: Boolean = true,
    val selectedWatchModel: WatchModelOption = WatchModelCatalog.default,
    val modelPickerVisible: Boolean = false,
) {
    val previewManeuver: ManeuverCode get() = ManeuverCode.TURN_RIGHT
    val isSquareWatch: Boolean get() = selectedWatchModel.shape == WatchShape.SQUARE
    val modeLabelKey: LangKeys
        get() = if (ambient) LangKeys.WATCH_DISPLAY_MODE_AMBIENT else LangKeys.WATCH_DISPLAY_MODE_ACTIVE
    val distanceTextKey: LangKeys
        get() = if (useMiles) LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_MI else LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_KM
    val streetMaxLines: Int get() = if (streetTwoLines) TWO_LINES else ONE_LINE

    /** Mode tabs differ between Android Mirroring (no map) and Fase 1B Turn-by-Turn route mode. */
    val availableDisplayModes: List<WatchDisplayMode>
        get() = if (sourceMode == WatchSourceMode.PETA_ROUTE) {
            listOf(WatchDisplayMode.COMPACT, WatchDisplayMode.MAP, WatchDisplayMode.HUD)
        } else {
            listOf(WatchDisplayMode.COMPACT, WatchDisplayMode.HUD, WatchDisplayMode.AOD)
        }

    val showsHudStylePicker: Boolean get() = displayMode == WatchDisplayMode.HUD

    val showsInlineToggles: Boolean
        get() = displayMode == WatchDisplayMode.HUD &&
            (hudStyle == WatchHudStyle.CAPSULE || hudStyle == WatchHudStyle.DIAL)

    val visibleTiles: List<WatchDisplayTile>
        get() = if (sourceMode == WatchSourceMode.PETA_ROUTE) {
            listOf(
                WatchDisplayTile.MAP_MODE,
                WatchDisplayTile.TEXT_COLOR,
                WatchDisplayTile.INFO,
                WatchDisplayTile.VIBRATION,
                WatchDisplayTile.AOD,
                WatchDisplayTile.UNITS,
            )
        } else {
            listOf(
                WatchDisplayTile.TEXT_COLOR,
                WatchDisplayTile.INFO,
                WatchDisplayTile.VIBRATION,
                WatchDisplayTile.AOD,
            )
        }

    companion object {
        const val ONE_LINE = 1
        const val TWO_LINES = 2

        fun placeholder(locale: AppLocale = AppLocale.ID): WatchDisplayUiState =
            WatchDisplayUiState(locale = locale)
    }
}

internal fun UiSessionState.toWatchDisplayUiState(modelPickerVisible: Boolean = false): WatchDisplayUiState =
    WatchDisplayUiState(
        locale = preferences.locale,
        ambient = preferences.watchAmbient,
        streetTwoLines = preferences.streetTwoLines,
        useMiles = preferences.useMiles,
        sourceMode = preferences.watchSourceMode,
        displayMode = preferences.watchDisplayMode,
        hudStyle = preferences.watchHudStyle,
        showCenterEta = preferences.showCenterEta,
        showRingProgress = preferences.showRingProgress,
        showStreetBottom = preferences.showStreetBottom,
        selectedWatchModel = WatchModelCatalog.find(preferences.selectedWatchModelId),
        modelPickerVisible = modelPickerVisible,
    )

sealed interface WatchDisplayUiAction {
    data class SetAmbient(val enabled: Boolean) : WatchDisplayUiAction
    data class SetStreetTwoLines(val enabled: Boolean) : WatchDisplayUiAction
    data class SetUseMiles(val enabled: Boolean) : WatchDisplayUiAction
    data class SelectSourceMode(val mode: WatchSourceMode) : WatchDisplayUiAction
    data class SelectDisplayMode(val mode: WatchDisplayMode) : WatchDisplayUiAction
    data class SelectHudStyle(val style: WatchHudStyle) : WatchDisplayUiAction
    data class SetShowCenterEta(val enabled: Boolean) : WatchDisplayUiAction
    data class SetShowRingProgress(val enabled: Boolean) : WatchDisplayUiAction
    data class SetShowStreetBottom(val enabled: Boolean) : WatchDisplayUiAction
    data object OpenModelPicker : WatchDisplayUiAction
    data object DismissModelPicker : WatchDisplayUiAction
    data class SelectWatchModel(val modelId: String) : WatchDisplayUiAction
    data class OpenTile(val tile: WatchDisplayTile) : WatchDisplayUiAction
    data object OpenPreview : WatchDisplayUiAction
    data object Dismiss : WatchDisplayUiAction
}

sealed interface WatchDisplayUiEvent {
    data object OpenFullPreview : WatchDisplayUiEvent
    data object OpenTextColor : WatchDisplayUiEvent
    data object OpenScreenInfo : WatchDisplayUiEvent
    data object OpenMapMode : WatchDisplayUiEvent
    data object OpenDemoPreview : WatchDisplayUiEvent
    data object OpenGuidance : WatchDisplayUiEvent
    data object Dismiss : WatchDisplayUiEvent
}
