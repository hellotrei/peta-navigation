package id.peta.nav.feature.disclosure

import androidx.lifecycle.ViewModel
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ConnectionRoute
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class DisclosureViewModel(
    @Suppress("unused") private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DisclosureUiState.placeholder(locale = sessionStore.state.value.preferences.locale),
    )
    val uiState: StateFlow<DisclosureUiState> = _uiState.asStateFlow()

    fun onAction(action: DisclosureUiAction) {
        when (action) {
            DisclosureUiAction.Accept -> accept()
            DisclosureUiAction.Dismiss -> dismiss()
        }
    }

    private fun accept() {
        sessionStore.setNotificationAccess(true)
        _uiState.update { it.copy(acknowledged = true) }
        logger.event(LogCategory.LIFECYCLE, "DISCLOSURE_ACCEPTED")
        navigator.navigate(ConnectionRoute)
    }

    private fun dismiss() {
        logger.event(LogCategory.LIFECYCLE, "DISCLOSURE_DISMISSED")
        navigator.goBack()
    }
}
