package id.peta.nav.feature.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.feature.demo.api.DemoModeRoute
import id.peta.nav.navigation.NearbyWatchesRoute
import id.peta.nav.navigation.ReposterSettingsRoute
import id.peta.nav.navigation.WatchBrandRoute
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WelcomeViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        WelcomeUiState.placeholder(sessionStore.state.value.preferences.locale),
    )
    val uiState: StateFlow<WelcomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { store ->
                _uiState.update { it.copy(locale = store.preferences.locale) }
            }
        }
    }

    fun onAction(action: WelcomeUiAction) {
        when (action) {
            WelcomeUiAction.ConnectWatch -> open("WELCOME_CONNECT", NearbyWatchesRoute)
            WelcomeUiAction.PickOtherBrand -> open("WELCOME_BRAND", WatchBrandRoute)
            WelcomeUiAction.OpenReposter -> open("WELCOME_REPOSTER", ReposterSettingsRoute)
            WelcomeUiAction.OpenDemo -> open("WELCOME_DEMO", DemoModeRoute(_uiState.value.locale.name))
        }
    }

    private fun open(code: String, key: androidx.navigation3.runtime.NavKey) {
        logger.event(LogCategory.LIFECYCLE, code)
        navigator.navigate(key)
    }
}
