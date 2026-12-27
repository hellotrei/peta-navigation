package id.peta.nav.feature.settings.display

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.model.WatchDisplayMode
import id.peta.nav.shared.model.WatchHudStyle
import id.peta.nav.shared.model.WatchModelCatalog
import id.peta.nav.shared.model.WatchSourceMode
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WatchDisplayViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private var pickerVisible: Boolean = false

    private val _uiState = MutableStateFlow(sessionStore.state.value.toWatchDisplayUiState())
    val uiState: StateFlow<WatchDisplayUiState> = _uiState.asStateFlow()

    private val _events = Channel<WatchDisplayUiEvent>(Channel.BUFFERED)
    val events: Flow<WatchDisplayUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _uiState.value = state.toWatchDisplayUiState(modelPickerVisible = pickerVisible)
            }
        }
    }

    fun onAction(action: WatchDisplayUiAction) {
        when (action) {
            is WatchDisplayUiAction.SetAmbient -> setAmbient(action.enabled)
            is WatchDisplayUiAction.SetStreetTwoLines -> setStreetTwoLines(action.enabled)
            is WatchDisplayUiAction.SetUseMiles -> setUseMiles(action.enabled)
            is WatchDisplayUiAction.SelectSourceMode -> selectSourceMode(action.mode)
            is WatchDisplayUiAction.SelectDisplayMode -> selectDisplayMode(action.mode)
            is WatchDisplayUiAction.SelectHudStyle -> selectHudStyle(action.style)
            is WatchDisplayUiAction.SetShowCenterEta -> {
                sessionStore.updatePreferences { it.copy(showCenterEta = action.enabled) }
                logToggle("WATCH_DISPLAY_ETA_CENTER_TOGGLED", action.enabled)
            }
            is WatchDisplayUiAction.SetShowRingProgress -> {
                sessionStore.updatePreferences { it.copy(showRingProgress = action.enabled) }
                logToggle("WATCH_DISPLAY_RING_TOGGLED", action.enabled)
            }
            is WatchDisplayUiAction.SetShowStreetBottom -> {
                sessionStore.updatePreferences { it.copy(showStreetBottom = action.enabled) }
                logToggle("WATCH_DISPLAY_STREET_BOTTOM_TOGGLED", action.enabled)
            }
            WatchDisplayUiAction.OpenModelPicker -> setPickerVisible(true)
            WatchDisplayUiAction.DismissModelPicker -> setPickerVisible(false)
            is WatchDisplayUiAction.SelectWatchModel -> selectWatchModel(action.modelId)
            is WatchDisplayUiAction.OpenTile -> handleTile(action.tile)
            WatchDisplayUiAction.OpenPreview -> emit(WatchDisplayUiEvent.OpenDemoPreview)
            WatchDisplayUiAction.Dismiss -> emit(WatchDisplayUiEvent.Dismiss)
        }
    }

    private fun setAmbient(enabled: Boolean) {
        sessionStore.updatePreferences {
            val nextMode = when {
                enabled -> WatchDisplayMode.AOD
                it.watchDisplayMode == WatchDisplayMode.AOD -> WatchDisplayMode.COMPACT
                else -> it.watchDisplayMode
            }
            it.copy(watchAmbient = enabled, watchDisplayMode = nextMode)
        }
        logToggle("WATCH_DISPLAY_AMBIENT_TOGGLED", enabled)
    }

    private fun setStreetTwoLines(enabled: Boolean) {
        sessionStore.updatePreferences { it.copy(streetTwoLines = enabled) }
        logToggle("WATCH_DISPLAY_STREET_LINES_TOGGLED", enabled)
    }

    private fun setUseMiles(enabled: Boolean) {
        sessionStore.updatePreferences { it.copy(useMiles = enabled) }
        logToggle("WATCH_DISPLAY_UNITS_TOGGLED", enabled)
    }

    private fun selectSourceMode(mode: WatchSourceMode) {
        sessionStore.updatePreferences { prefs ->
            val adjustedMode = when {
                mode == WatchSourceMode.MIRRORING_MAPS && prefs.watchDisplayMode == WatchDisplayMode.MAP ->
                    WatchDisplayMode.COMPACT
                mode == WatchSourceMode.PETA_ROUTE && prefs.watchDisplayMode == WatchDisplayMode.AOD ->
                    WatchDisplayMode.MAP
                else -> prefs.watchDisplayMode
            }
            prefs.copy(
                watchSourceMode = mode,
                watchDisplayMode = adjustedMode,
                watchAmbient = adjustedMode == WatchDisplayMode.AOD,
            )
        }
        logger.event(LogCategory.LIFECYCLE, "WATCH_DISPLAY_SOURCE", mapOf("mode" to mode.ordinal.toLong()))
    }

    private fun selectDisplayMode(mode: WatchDisplayMode) {
        sessionStore.updatePreferences { prefs ->
            val resolved = if (mode == WatchDisplayMode.MAP && prefs.watchSourceMode == WatchSourceMode.MIRRORING_MAPS) {
                WatchDisplayMode.COMPACT
            } else {
                mode
            }
            prefs.copy(
                watchDisplayMode = resolved,
                watchAmbient = resolved == WatchDisplayMode.AOD,
            )
        }
        logger.event(LogCategory.LIFECYCLE, "WATCH_DISPLAY_MODE", mapOf("mode" to mode.ordinal.toLong()))
    }

    private fun selectHudStyle(style: WatchHudStyle) {
        sessionStore.updatePreferences { it.copy(watchHudStyle = style) }
        logger.event(LogCategory.LIFECYCLE, "WATCH_DISPLAY_HUD_STYLE", mapOf("style" to style.ordinal.toLong()))
    }

    private fun selectWatchModel(modelId: String) {
        val model = WatchModelCatalog.find(modelId)
        pickerVisible = false
        sessionStore.updatePreferences { it.copy(selectedWatchModelId = model.id) }
        logger.event(LogCategory.LIFECYCLE, "WATCH_MODEL_SELECTED", mapOf("shape" to model.shape.ordinal.toLong()))
    }

    private fun setPickerVisible(visible: Boolean) {
        pickerVisible = visible
        _uiState.update { it.copy(modelPickerVisible = visible) }
    }

    private fun handleTile(tile: WatchDisplayTile) {
        when (tile) {
            WatchDisplayTile.MAP_MODE -> {
                selectSourceMode(WatchSourceMode.PETA_ROUTE)
                selectDisplayMode(WatchDisplayMode.MAP)
            }
            WatchDisplayTile.TEXT_COLOR -> setStreetTwoLines(!_uiState.value.streetTwoLines)
            WatchDisplayTile.INFO -> {
                val next = !_uiState.value.showCenterEta
                sessionStore.updatePreferences { it.copy(showCenterEta = next) }
                logToggle("WATCH_DISPLAY_ETA_CENTER_TOGGLED", next)
            }
            WatchDisplayTile.VIBRATION -> emit(WatchDisplayUiEvent.OpenGuidance)
            WatchDisplayTile.AOD -> setAmbient(!_uiState.value.ambient)
            WatchDisplayTile.UNITS -> setUseMiles(!_uiState.value.useMiles)
        }
    }

    private fun logToggle(code: String, enabled: Boolean) {
        logger.event(LogCategory.LIFECYCLE, code, mapOf("enabled" to if (enabled) 1L else 0L))
    }

    private fun emit(event: WatchDisplayUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
