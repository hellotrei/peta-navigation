package id.peta.nav.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.AboutRoute
import id.peta.nav.navigation.DiagnosticsRoute
import id.peta.nav.navigation.GuidanceSettingsRoute
import id.peta.nav.navigation.LanguageSettingsRoute
import id.peta.nav.navigation.OtaUpdatesRoute
import id.peta.nav.navigation.PaywallRoute
import id.peta.nav.navigation.PrivacySettingsRoute
import id.peta.nav.navigation.ReposterSettingsRoute
import id.peta.nav.navigation.WatchDisplaySettingsRoute
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toSettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _uiState.value = _uiState.value.copy(locale = state.preferences.locale)
            }
        }
    }

    fun onAction(action: SettingsUiAction) {
        when (action) {
            is SettingsUiAction.OpenRow -> openRow(action.id)
        }
    }

    private fun openRow(id: SettingsRowId) {
        logger.event(LogCategory.LIFECYCLE, "SETTINGS_ROW_OPENED", mapOf("row" to id.ordinal.toLong()))
        navigator.navigate(routeFor(id))
    }

    private fun routeFor(id: SettingsRowId): NavKey = when (id) {
        SettingsRowId.PRO -> PaywallRoute
        SettingsRowId.GUIDANCE -> GuidanceSettingsRoute
        SettingsRowId.WATCH_DISPLAY -> WatchDisplaySettingsRoute
        SettingsRowId.REPOSTER -> ReposterSettingsRoute
        SettingsRowId.STABILITY -> DiagnosticsRoute
        SettingsRowId.LANGUAGE -> LanguageSettingsRoute
        SettingsRowId.PRIVACY -> PrivacySettingsRoute
        SettingsRowId.UPDATE -> OtaUpdatesRoute
        SettingsRowId.ABOUT -> AboutRoute
    }
}
