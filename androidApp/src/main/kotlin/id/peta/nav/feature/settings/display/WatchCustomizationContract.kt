package id.peta.nav.feature.settings.display

import androidx.compose.runtime.Immutable
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.model.MapOrientation
import id.peta.nav.shared.model.MapStyleMode
import id.peta.nav.shared.model.MapZoomLevel
import id.peta.nav.shared.model.WatchAccentColor
import id.peta.nav.shared.model.WatchDisplayMode
import id.peta.nav.shared.model.WatchHudStyle
import id.peta.nav.shared.model.WatchModelCatalog
import id.peta.nav.shared.model.WatchModelOption
import id.peta.nav.shared.model.WatchShape
import id.peta.nav.shared.model.WatchTextSize

/** Shared immutable state for Page 5 Watch Customization screens (13, 14, 15, 18). */
@Immutable
data class WatchCustomizationUiState(
    val locale: AppLocale = AppLocale.ID,
    val textSize: WatchTextSize = WatchTextSize.NORMAL,
    val accentColor: WatchAccentColor = WatchAccentColor.EMERALD,
    val streetTwoLines: Boolean = true,
    val boldDistance: Boolean = true,
    val showClock: Boolean = true,
    val showEta: Boolean = true,
    val showRemainingDistance: Boolean = true,
    val showStepIndex: Boolean = false,
    val showHapticBadge: Boolean = true,
    val mapOrientation: MapOrientation = MapOrientation.HEADING_UP,
    val mapZoomLevel: MapZoomLevel = MapZoomLevel.MEDIUM,
    val mapStyleMode: MapStyleMode = MapStyleMode.DARK,
    val autoAodOnMap: Boolean = true,
    val hideSmallLabels: Boolean = true,
    val displayMode: WatchDisplayMode = WatchDisplayMode.HUD,
    val hudStyle: WatchHudStyle = WatchHudStyle.LANE,
    val ambient: Boolean = false,
    val useMiles: Boolean = false,
    val showCenterEta: Boolean = true,
    val showRingProgress: Boolean = true,
    val showStreetBottom: Boolean = true,
    val selectedWatchModel: WatchModelOption = WatchModelCatalog.default,
) {
    val activeInfoCount: Int
        get() = listOf(showClock, showEta, showRemainingDistance, showStepIndex, showHapticBadge).count { it }

    val isSquarePreview: Boolean get() = selectedWatchModel.shape == WatchShape.SQUARE

    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): WatchCustomizationUiState =
            WatchCustomizationUiState(locale = locale)
    }
}

internal fun UiSessionState.toWatchCustomizationUiState(): WatchCustomizationUiState =
    WatchCustomizationUiState(
        locale = preferences.locale,
        textSize = preferences.watchTextSize,
        accentColor = preferences.watchAccentColor,
        streetTwoLines = preferences.streetTwoLines,
        boldDistance = preferences.boldDistance,
        showClock = preferences.showClock,
        showEta = preferences.showEta,
        showRemainingDistance = preferences.showRemainingDistance,
        showStepIndex = preferences.showStepIndex,
        showHapticBadge = preferences.showHapticBadge,
        mapOrientation = preferences.mapOrientation,
        mapZoomLevel = preferences.mapZoomLevel,
        mapStyleMode = preferences.mapStyleMode,
        autoAodOnMap = preferences.autoAodOnMap,
        hideSmallLabels = preferences.hideSmallLabels,
        displayMode = preferences.watchDisplayMode,
        hudStyle = preferences.watchHudStyle,
        ambient = preferences.watchAmbient,
        useMiles = preferences.useMiles,
        showCenterEta = preferences.showCenterEta,
        showRingProgress = preferences.showRingProgress,
        showStreetBottom = preferences.showStreetBottom,
        selectedWatchModel = WatchModelCatalog.find(preferences.selectedWatchModelId),
    )

sealed interface WatchCustomizationUiAction {
    data class SetTextSize(val size: WatchTextSize) : WatchCustomizationUiAction
    data class SetAccentColor(val color: WatchAccentColor) : WatchCustomizationUiAction
    data class SetStreetTwoLines(val enabled: Boolean) : WatchCustomizationUiAction
    data class SetBoldDistance(val enabled: Boolean) : WatchCustomizationUiAction
    data object ResetTextColor : WatchCustomizationUiAction

    data class SetShowClock(val enabled: Boolean) : WatchCustomizationUiAction
    data class SetShowEta(val enabled: Boolean) : WatchCustomizationUiAction
    data class SetShowRemainingDistance(val enabled: Boolean) : WatchCustomizationUiAction
    data class SetShowStepIndex(val enabled: Boolean) : WatchCustomizationUiAction
    data class SetShowHapticBadge(val enabled: Boolean) : WatchCustomizationUiAction

    data class SetMapOrientation(val orientation: MapOrientation) : WatchCustomizationUiAction
    data class SetMapZoomLevel(val zoom: MapZoomLevel) : WatchCustomizationUiAction
    data class SetMapStyleMode(val style: MapStyleMode) : WatchCustomizationUiAction
    data class SetAutoAodOnMap(val enabled: Boolean) : WatchCustomizationUiAction
    data class SetHideSmallLabels(val enabled: Boolean) : WatchCustomizationUiAction

    data class SelectPreviewShape(val isSquare: Boolean, val ambient: Boolean) : WatchCustomizationUiAction
    data class SelectPreviewStyle(val mode: WatchDisplayMode, val hudStyle: WatchHudStyle) : WatchCustomizationUiAction
    data object TestVibration : WatchCustomizationUiAction
    data object OpenSimulation : WatchCustomizationUiAction
    data object ApplyAndClose : WatchCustomizationUiAction
    data object Dismiss : WatchCustomizationUiAction
}

sealed interface WatchCustomizationUiEvent {
    data object OpenGuidance : WatchCustomizationUiEvent
    data object OpenDemoMode : WatchCustomizationUiEvent
    data object Dismiss : WatchCustomizationUiEvent
}
