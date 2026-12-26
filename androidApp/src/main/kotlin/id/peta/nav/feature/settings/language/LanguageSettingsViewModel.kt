package id.peta.nav.feature.settings.language

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.i18n.AppLocale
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

class LanguageSettingsViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toLanguageSettingsUiState())
    val uiState: StateFlow<LanguageSettingsUiState> = _uiState.asStateFlow()

    private val _events = Channel<LanguageSettingsUiEvent>(Channel.BUFFERED)
    val events: Flow<LanguageSettingsUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _uiState.value = state.toLanguageSettingsUiState()
            }
        }
    }

    fun onAction(action: LanguageSettingsUiAction) {
        when (action) {
            is LanguageSettingsUiAction.SelectLocale -> selectLocale(action.locale)
            LanguageSettingsUiAction.Dismiss -> emit(LanguageSettingsUiEvent.Dismiss)
        }
    }

    /** Locale lives in [UiSessionStore], so the whole nav tree re-reads LangProvider live. */
    private fun selectLocale(locale: AppLocale) {
        sessionStore.updatePreferences { it.copy(locale = locale) }
        logger.event(
            LogCategory.LIFECYCLE,
            "LANGUAGE_SELECTED",
            mapOf("locale" to locale.ordinal.toLong()),
        )
    }

    private fun emit(event: LanguageSettingsUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
