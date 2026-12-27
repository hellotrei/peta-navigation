package id.peta.nav.feature.settings.guidance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.model.HapticCode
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

class GuidanceSettingsViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toGuidanceSettingsUiState())
    val uiState: StateFlow<GuidanceSettingsUiState> = _uiState.asStateFlow()

    /** Hardware haptic preview effect only; dismissal mutates [navigator]. */
    private val _events = Channel<GuidanceSettingsUiEvent>(Channel.BUFFERED)
    val events: Flow<GuidanceSettingsUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _uiState.value = state.toGuidanceSettingsUiState()
            }
        }
    }

    fun onAction(action: GuidanceSettingsUiAction) {
        when (action) {
            is GuidanceSettingsUiAction.SetHapticEnabled -> setHapticEnabled(action.enabled)
            is GuidanceSettingsUiAction.TestPattern -> testPattern(action.haptic)
            GuidanceSettingsUiAction.Dismiss -> navigator.goBack()
        }
    }

    private fun setHapticEnabled(enabled: Boolean) {
        sessionStore.updatePreferences { it.copy(hapticEnabled = enabled) }
        logger.event(
            LogCategory.LIFECYCLE,
            "GUIDANCE_HAPTIC_TOGGLED",
            mapOf("enabled" to if (enabled) 1L else 0L),
        )
    }

    /** Manual preview always fires so the rider can feel the pattern before turning haptics on. */
    private fun testPattern(haptic: HapticCode) {
        logger.event(LogCategory.LIFECYCLE, "GUIDANCE_PATTERN_TESTED", mapOf("haptic" to haptic.ordinal.toLong()))
        viewModelScope.launch(dispatchers.main) { _events.send(GuidanceSettingsUiEvent.Vibrate(haptic)) }
    }
}
