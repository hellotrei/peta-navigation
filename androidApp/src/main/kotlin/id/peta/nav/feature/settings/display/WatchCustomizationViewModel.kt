package id.peta.nav.feature.settings.display

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.model.WatchAccentColor
import id.peta.nav.shared.model.WatchDisplayMode
import id.peta.nav.shared.model.WatchModelCatalog
import id.peta.nav.shared.model.WatchShape
import id.peta.nav.shared.model.WatchTextSize
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Shared ViewModel for Screens 13 (Text & Color), 14 (Info), 15 (Mode & Map), and 18 (Full Preview). */
class WatchCustomizationViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toWatchCustomizationUiState())
    val uiState: StateFlow<WatchCustomizationUiState> = _uiState.asStateFlow()

    private val _events = Channel<WatchCustomizationUiEvent>(Channel.BUFFERED)
    val events: Flow<WatchCustomizationUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _uiState.value = state.toWatchCustomizationUiState()
            }
        }
    }

    fun onAction(action: WatchCustomizationUiAction) {
        when (action) {
            is WatchCustomizationUiAction.SetTextSize -> update("WD_TEXT_SIZE", action.size.ordinal.toLong()) {
                it.copy(watchTextSize = action.size)
            }
            is WatchCustomizationUiAction.SetAccentColor -> update("WD_ACCENT", action.color.ordinal.toLong()) {
                it.copy(watchAccentColor = action.color)
            }
            is WatchCustomizationUiAction.SetStreetTwoLines -> updateFlag("WD_STREET_LINES", action.enabled) {
                it.copy(streetTwoLines = action.enabled)
            }
            is WatchCustomizationUiAction.SetBoldDistance -> updateFlag("WD_BOLD_DIST", action.enabled) {
                it.copy(boldDistance = action.enabled)
            }
            WatchCustomizationUiAction.ResetTextColor -> {
                sessionStore.updatePreferences {
                    it.copy(
                        watchTextSize = WatchTextSize.NORMAL,
                        watchAccentColor = WatchAccentColor.EMERALD,
                        streetTwoLines = true,
                        boldDistance = true,
                    )
                }
                logger.event(LogCategory.LIFECYCLE, "WD_TEXT_COLOR_RESET")
            }
            is WatchCustomizationUiAction.SetShowClock -> updateFlag("WD_INFO_CLOCK", action.enabled) {
                it.copy(showClock = action.enabled)
            }
            is WatchCustomizationUiAction.SetShowEta -> updateFlag("WD_INFO_ETA", action.enabled) {
                it.copy(showEta = action.enabled, showCenterEta = action.enabled)
            }
            is WatchCustomizationUiAction.SetShowRemainingDistance -> updateFlag("WD_INFO_REMAIN", action.enabled) {
                it.copy(showRemainingDistance = action.enabled)
            }
            is WatchCustomizationUiAction.SetShowStepIndex -> updateFlag("WD_INFO_STEP", action.enabled) {
                it.copy(showStepIndex = action.enabled)
            }
            is WatchCustomizationUiAction.SetShowHapticBadge -> updateFlag("WD_INFO_HAPTIC", action.enabled) {
                it.copy(showHapticBadge = action.enabled)
            }
            is WatchCustomizationUiAction.SetMapOrientation -> update("WD_MAP_ORIENT", action.orientation.ordinal.toLong()) {
                it.copy(mapOrientation = action.orientation)
            }
            is WatchCustomizationUiAction.SetMapZoomLevel -> update("WD_MAP_ZOOM", action.zoom.ordinal.toLong()) {
                it.copy(mapZoomLevel = action.zoom)
            }
            is WatchCustomizationUiAction.SetMapStyleMode -> update("WD_MAP_STYLE", action.style.ordinal.toLong()) {
                it.copy(mapStyleMode = action.style)
            }
            is WatchCustomizationUiAction.SetAutoAodOnMap -> updateFlag("WD_MAP_AUTO_AOD", action.enabled) {
                it.copy(autoAodOnMap = action.enabled)
            }
            is WatchCustomizationUiAction.SetHideSmallLabels -> updateFlag("WD_MAP_HIDE_LABELS", action.enabled) {
                it.copy(hideSmallLabels = action.enabled)
            }
            is WatchCustomizationUiAction.SelectPreviewShape -> {
                val targetModel = WatchModelCatalog.options.first {
                    it.shape == if (action.isSquare) WatchShape.SQUARE else WatchShape.ROUND
                }
                sessionStore.updatePreferences {
                    it.copy(
                        selectedWatchModelId = targetModel.id,
                        watchAmbient = action.ambient,
                        watchDisplayMode = if (action.ambient) WatchDisplayMode.AOD else it.watchDisplayMode.let { m ->
                            if (m == WatchDisplayMode.AOD) WatchDisplayMode.HUD else m
                        },
                    )
                }
                logger.event(
                    LogCategory.LIFECYCLE,
                    "WD_PREVIEW_SHAPE",
                    mapOf("square" to if (action.isSquare) 1L else 0L, "aod" to if (action.ambient) 1L else 0L),
                )
            }
            is WatchCustomizationUiAction.SelectPreviewStyle -> {
                sessionStore.updatePreferences {
                    it.copy(
                        watchDisplayMode = action.mode,
                        watchHudStyle = action.hudStyle,
                        watchAmbient = action.mode == WatchDisplayMode.AOD,
                    )
                }
                logger.event(LogCategory.LIFECYCLE, "WD_PREVIEW_STYLE", mapOf("style" to action.hudStyle.ordinal.toLong()))
            }
            WatchCustomizationUiAction.TestVibration -> emit(WatchCustomizationUiEvent.OpenGuidance)
            WatchCustomizationUiAction.OpenSimulation -> emit(WatchCustomizationUiEvent.OpenDemoMode)
            WatchCustomizationUiAction.ApplyAndClose,
            WatchCustomizationUiAction.Dismiss,
            -> emit(WatchCustomizationUiEvent.Dismiss)
        }
    }

    private fun update(
        code: String,
        value: Long,
        transform: (id.peta.nav.data.SessionPreferences) -> id.peta.nav.data.SessionPreferences,
    ) {
        sessionStore.updatePreferences(transform)
        logger.event(LogCategory.LIFECYCLE, code, mapOf("val" to value))
    }

    private fun updateFlag(
        code: String,
        enabled: Boolean,
        transform: (id.peta.nav.data.SessionPreferences) -> id.peta.nav.data.SessionPreferences,
    ) {
        update(code, if (enabled) 1L else 0L, transform)
    }

    private fun emit(event: WatchCustomizationUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
