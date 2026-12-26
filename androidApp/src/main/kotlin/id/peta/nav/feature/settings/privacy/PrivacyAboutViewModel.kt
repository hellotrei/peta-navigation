package id.peta.nav.feature.settings.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.data.SessionPreferences
import id.peta.nav.data.UiSessionStore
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

class PrivacyAboutViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _privacyState = MutableStateFlow(sessionStore.state.value.toPrivacySettingsUiState())
    val privacyState: StateFlow<PrivacySettingsUiState> = _privacyState.asStateFlow()

    private val _otaState = MutableStateFlow(OtaUpdatesUiState.placeholder())
    val otaState: StateFlow<OtaUpdatesUiState> = _otaState.asStateFlow()

    private val _aboutState = MutableStateFlow(AboutUiState.placeholder())
    val aboutState: StateFlow<AboutUiState> = _aboutState.asStateFlow()

    private val _privacyEvents = Channel<PrivacySettingsUiEvent>(Channel.BUFFERED)
    val privacyEvents: Flow<PrivacySettingsUiEvent> = _privacyEvents.receiveAsFlow()

    private val _otaEvents = Channel<OtaUpdatesUiEvent>(Channel.BUFFERED)
    val otaEvents: Flow<OtaUpdatesUiEvent> = _otaEvents.receiveAsFlow()

    private val _aboutEvents = Channel<AboutUiEvent>(Channel.BUFFERED)
    val aboutEvents: Flow<AboutUiEvent> = _aboutEvents.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _privacyState.value = state.toPrivacySettingsUiState(
                    localDataCleared = _privacyState.value.localDataCleared,
                )
                _otaState.value = _otaState.value.copy(locale = state.preferences.locale)
                _aboutState.value = _aboutState.value.copy(locale = state.preferences.locale)
            }
        }
    }

    fun onPrivacyAction(action: PrivacySettingsUiAction) {
        when (action) {
            is PrivacySettingsUiAction.SetTelemetryOptIn -> setTelemetryOptIn(action.enabled)
            PrivacySettingsUiAction.ClearLocalData -> clearLocalData()
            PrivacySettingsUiAction.Dismiss -> emitPrivacy(PrivacySettingsUiEvent.Dismiss)
        }
    }

    fun onOtaAction(action: OtaUpdatesUiAction) {
        when (action) {
            OtaUpdatesUiAction.CheckUpdate -> checkUpdate()
            OtaUpdatesUiAction.Dismiss -> emitOta(OtaUpdatesUiEvent.Dismiss)
        }
    }

    fun onAboutAction(action: AboutUiAction) {
        when (action) {
            AboutUiAction.Dismiss -> emitAbout(AboutUiEvent.Dismiss)
        }
    }

    private fun setTelemetryOptIn(enabled: Boolean) {
        sessionStore.updatePreferences { it.copy(telemetryOptIn = enabled) }
        logger.event(
            LogCategory.LIFECYCLE,
            "PRIVACY_TELEMETRY_TOGGLED",
            mapOf("enabled" to if (enabled) 1L else 0L),
        )
    }

    /** Resets every local preference except the picked language so the screen stays readable. */
    private fun clearLocalData() {
        sessionStore.updatePreferences { SessionPreferences(locale = it.locale) }
        _privacyState.value = _privacyState.value.copy(localDataCleared = true)
        logger.event(LogCategory.LIFECYCLE, "PRIVACY_LOCAL_DATA_CLEARED")
    }

    private fun checkUpdate() {
        val state = _otaState.value
        _otaState.value = state.copy(checked = true)
        logger.event(
            LogCategory.LIFECYCLE,
            "OTA_UPDATE_CHECKED",
            mapOf(
                "pack_version" to state.packVersion.toLong(),
                "healthy" to if (state.packHealthy) 1L else 0L,
            ),
        )
    }

    private fun emitPrivacy(event: PrivacySettingsUiEvent) {
        viewModelScope.launch(dispatchers.main) { _privacyEvents.send(event) }
    }

    private fun emitOta(event: OtaUpdatesUiEvent) {
        viewModelScope.launch(dispatchers.main) { _otaEvents.send(event) }
    }

    private fun emitAbout(event: AboutUiEvent) {
        viewModelScope.launch(dispatchers.main) { _aboutEvents.send(event) }
    }
}
