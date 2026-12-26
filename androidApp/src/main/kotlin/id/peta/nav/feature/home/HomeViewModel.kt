package id.peta.nav.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.core.platform.OemManufacturer
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val dispatchers: DispatcherProvider,
    private val clock: MonotonicClock,
    private val logger: SafeLogger,
    oemManufacturer: OemManufacturer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState.placeholder(oemLabel = oemManufacturer.name))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _events = Channel<HomeUiEvent>(Channel.BUFFERED)
    val events: Flow<HomeUiEvent> = _events.receiveAsFlow()

    fun onAction(action: HomeUiAction) {
        when (action) {
            HomeUiAction.RunPocketPing -> {
                logger.event(LogCategory.DIAGNOSTICS, "PING_REQUESTED", mapOf("mono_ms" to clock.nowMs()))
                emit(HomeUiEvent.ShowMessage(LangKeys.HOME_PING_SENT_MSG))
            }
            HomeUiAction.OpenOemWizard -> {
                logger.event(LogCategory.LIFECYCLE, "OEM_WIZARD_REQUESTED")
                emit(HomeUiEvent.ShowMessage(LangKeys.HOME_WIZARD_PLACEHOLDER_MSG))
            }
            HomeUiAction.ToggleLocale -> {
                _uiState.update { state ->
                    val next = if (state.locale == AppLocale.ID) AppLocale.EN else AppLocale.ID
                    state.copy(locale = next)
                }
            }
            HomeUiAction.RequestNotifDisclosure -> _uiState.update { it.copy(showDisclosure = true) }
            HomeUiAction.DismissDisclosure -> _uiState.update { it.copy(showDisclosure = false) }
            HomeUiAction.AcceptDisclosure -> {
                _uiState.update { it.copy(showDisclosure = false) }
                logger.event(LogCategory.LIFECYCLE, "DISCLOSURE_ACCEPTED")
            }
        }
    }

    private fun emit(event: HomeUiEvent) {
        viewModelScope.launch(dispatchers.main) {
            _events.send(event)
        }
    }
}
